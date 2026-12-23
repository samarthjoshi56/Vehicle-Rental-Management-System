-- Restrict profile updates to customer-editable columns only.
revoke update on table public.profiles from authenticated;
grant update (full_name, phone, city, marketing_opt_in) on table public.profiles to authenticated;