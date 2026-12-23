grant update (status, updated_at) on public.bookings to authenticated;
drop policy if exists "bookings owner cancels own" on public.bookings;
create policy "bookings owner cancels own" on public.bookings for update to authenticated using ((select auth.uid())=user_id and status in ('pending_payment','confirmed') and pickup_at>now()) with check ((select auth.uid())=user_id and status='cancelled' and pickup_at>now());
drop policy if exists "bookings admin status updates" on public.bookings;
create policy "bookings admin status updates" on public.bookings for update to authenticated using (((select auth.jwt())->'app_metadata'->>'role')='admin') with check (((select auth.jwt())->'app_metadata'->>'role')='admin');
create or replace function public.cancel_booking(p_booking_id uuid) returns public.bookings language plpgsql security invoker set search_path='' as $$
declare v_booking public.bookings%rowtype;
begin
 if auth.uid() is null then raise exception 'You must sign in' using errcode='42501'; end if;
 update public.bookings set status='cancelled',updated_at=now() where id=p_booking_id and user_id=auth.uid() and status in ('pending_payment','confirmed') and pickup_at>now() returning * into v_booking;
 if not found then raise exception 'Booking cannot be cancelled'; end if;
 return v_booking;
end; $$;
revoke all on function public.cancel_booking(uuid) from public,anon;
grant execute on function public.cancel_booking(uuid) to authenticated;
create or replace function public.admin_update_booking_status(p_booking_id uuid,p_status text) returns public.bookings language plpgsql security invoker set search_path='' as $$
declare v_booking public.bookings%rowtype;
begin
 if auth.uid() is null or (auth.jwt()->'app_metadata'->>'role') is distinct from 'admin' then raise exception 'Administrator access required' using errcode='42501'; end if;
 if p_status not in ('confirmed','active','completed','cancelled') then raise exception 'Invalid booking status' using errcode='22023'; end if;
 select * into v_booking from public.bookings where id=p_booking_id for update;
 if not found then raise exception 'Booking not found' using errcode='P0002'; end if;
 if p_status='confirmed' and v_booking.payment_method not in ('cod','upi_demo') and not exists(select 1 from public.payments p where p.booking_id=v_booking.id and p.status='captured') then raise exception 'Verified payment required before confirmation' using errcode='23514'; end if;
 update public.bookings set status=p_status,updated_at=now() where id=p_booking_id returning * into v_booking;
 return v_booking;
end; $$;
revoke all on function public.admin_update_booking_status(uuid,text) from public,anon;
grant execute on function public.admin_update_booking_status(uuid,text) to authenticated;