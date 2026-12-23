-- Production hardening v1: least privilege and server-controlled booking transitions.
revoke all privileges on all tables in schema public from anon, authenticated, public;
revoke all privileges on all sequences in schema public from anon, authenticated, public;
grant select on public.vehicles to anon, authenticated;
grant insert, update on public.vehicles to authenticated;
grant select, update (full_name, phone, city, marketing_opt_in) on public.profiles to authenticated;
grant select on public.bookings, public.payments, public.email_events to authenticated;
alter default privileges in schema public revoke all on tables from anon, authenticated, public;
alter default privileges in schema public revoke all on sequences from anon, authenticated, public;
drop policy if exists "profiles insert own" on public.profiles;
drop policy if exists "bookings read own" on public.bookings;
drop policy if exists "payments read own" on public.payments;
drop policy if exists "admin reads all bookings" on public.bookings;
drop policy if exists "admin reads all payments" on public.payments;
drop policy if exists "bookings read own or admin" on public.bookings;
create policy "bookings read own or admin" on public.bookings for select to authenticated using ((select auth.uid())=user_id or (select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "payments read own or admin" on public.payments;
create policy "payments read own or admin" on public.payments for select to authenticated using ((select auth.uid())=user_id or (select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "admin manages vehicles" on public.vehicles;
create policy "admin manages vehicles" on public.vehicles for all to authenticated using ((select auth.jwt()->'app_metadata'->>'role')='admin') with check ((select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "bookings update own pending" on public.bookings;
drop policy if exists "admin updates bookings" on public.bookings;
drop policy if exists "bookings update own pending or admin" on public.bookings;
revoke all on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) from public, anon;
grant execute on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) to authenticated;
revoke all on function public.complete_demo_payment(uuid) from public, anon;
grant execute on function public.complete_demo_payment(uuid) to authenticated;
revoke all on function public.cancel_booking(uuid) from public, anon;
grant execute on function public.cancel_booking(uuid) to authenticated;
create or replace function public.admin_update_booking_status(p_booking_id uuid,p_status text)
returns public.bookings language plpgsql security definer set search_path='' as $$
declare v_booking public.bookings%rowtype;
begin
 if auth.uid() is null or (auth.jwt()->'app_metadata'->>'role') is distinct from 'admin' then
  raise exception 'Administrator access required' using errcode='42501';
 end if;
 if p_status not in ('confirmed','active','completed','cancelled') then
  raise exception 'Invalid booking status' using errcode='22023';
 end if;
 select * into v_booking from public.bookings where id=p_booking_id for update;
 if not found then raise exception 'Booking not found' using errcode='P0002'; end if;
 if p_status='confirmed' and v_booking.payment_method <> 'cod'
    and not exists(select 1 from public.payments p where p.booking_id=v_booking.id and p.status in ('simulated_success','captured')) then
  raise exception 'Verified payment required before confirmation' using errcode='23514';
 end if;
 update public.bookings set status=p_status,updated_at=now() where id=p_booking_id returning * into v_booking;
 return v_booking;
end; $$;
revoke all on function public.admin_update_booking_status(uuid,text) from public, anon;
grant execute on function public.admin_update_booking_status(uuid,text) to authenticated;
create index if not exists payments_booking_id_idx on public.payments(booking_id);
create index if not exists email_events_user_id_idx on public.email_events(user_id);
