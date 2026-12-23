alter function public.cancel_booking(uuid) set search_path='';
alter function public.complete_demo_payment(uuid) set search_path='';
revoke all on function public.complete_demo_payment(uuid) from public,anon,authenticated;
