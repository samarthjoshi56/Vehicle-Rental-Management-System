-- Remove redundant permissive policies and make JWT evaluation stable per statement.
drop policy if exists "active vehicles public read" on public.vehicles;
drop policy if exists "admin manages vehicles" on public.vehicles;
create policy "active vehicles public read" on public.vehicles for select to anon using (is_active=true);
create policy "vehicles read active or admin" on public.vehicles for select to authenticated using (is_active=true or ((select auth.jwt())->'app_metadata'->>'role')='admin');
create policy "admin inserts vehicles" on public.vehicles for insert to authenticated with check (((select auth.jwt())->'app_metadata'->>'role')='admin');
create policy "admin updates vehicles" on public.vehicles for update to authenticated using (((select auth.jwt())->'app_metadata'->>'role')='admin') with check (((select auth.jwt())->'app_metadata'->>'role')='admin');
create policy "admin deletes vehicles" on public.vehicles for delete to authenticated using (((select auth.jwt())->'app_metadata'->>'role')='admin');
drop policy if exists "bookings read own or admin" on public.bookings;
create policy "bookings read own or admin" on public.bookings for select to authenticated using ((select auth.uid())=user_id or ((select auth.jwt())->'app_metadata'->>'role')='admin');
drop policy if exists "payments read own or admin" on public.payments;
create policy "payments read own or admin" on public.payments for select to authenticated using ((select auth.uid())=user_id or ((select auth.jwt())->'app_metadata'->>'role')='admin');
create policy "payment webhook events deny clients" on public.payment_webhook_events for all to anon,authenticated using (false) with check (false);