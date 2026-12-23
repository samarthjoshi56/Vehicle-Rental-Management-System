-- Razorpay payment foundation. Live mode requires server secrets and a configured webhook.
alter table public.bookings drop constraint if exists bookings_payment_method_check;
alter table public.bookings add constraint bookings_payment_method_check check (payment_method in ('upi_demo','cod','razorpay'));
alter table public.payments drop constraint if exists payments_method_check;
alter table public.payments add constraint payments_method_check check (method in ('upi_demo','cod','razorpay'));
alter table public.payments drop constraint if exists payments_status_check;
alter table public.payments add constraint payments_status_check check (status in ('pending','creating','authorized','captured','simulated_success','pay_on_pickup','failed','refunded'));
alter table public.payments add column if not exists provider text, add column if not exists provider_order_id text, add column if not exists provider_payment_id text, add column if not exists signature_verified boolean not null default false, add column if not exists paid_at timestamptz, add column if not exists updated_at timestamptz not null default now();
create unique index if not exists payments_provider_order_id_uidx on public.payments(provider_order_id) where provider_order_id is not null;
create unique index if not exists payments_provider_payment_id_uidx on public.payments(provider_payment_id) where provider_payment_id is not null;
create table if not exists public.payment_webhook_events(id uuid primary key default gen_random_uuid(),provider text not null,provider_event_id text not null,event_type text not null,payload_sha256 text not null,received_at timestamptz not null default now(),processed_at timestamptz,processing_status text not null default 'received' check(processing_status in ('received','processed','ignored','failed')),unique(provider,provider_event_id));
alter table public.payment_webhook_events enable row level security;
revoke all on public.payment_webhook_events from anon,authenticated,public;
create or replace function public.create_booking(p_vehicle_id uuid,p_pickup_at timestamptz,p_return_at timestamptz,p_pickup_location text default null,p_return_location text default null,p_payment_method text default 'razorpay')
returns public.bookings language plpgsql security definer set search_path='' as $$
declare v_vehicle public.vehicles%rowtype; v_days integer; v_booking public.bookings%rowtype;
begin
 if auth.uid() is null then raise exception 'You must sign in to book a vehicle'; end if;
 if p_return_at<=p_pickup_at then raise exception 'Return time must be after pickup time'; end if;
 if p_pickup_at<=now() then raise exception 'Pickup must be in the future'; end if;
 if p_payment_method not in ('upi_demo','cod','razorpay') then raise exception 'Unsupported payment method'; end if;
 perform pg_advisory_xact_lock(hashtextextended(p_vehicle_id::text,0));
 select * into v_vehicle from public.vehicles where id=p_vehicle_id and is_active=true;
 if not found then raise exception 'Vehicle is not available'; end if;
 if exists(select 1 from public.bookings b where b.vehicle_id=p_vehicle_id and b.status in ('pending_payment','confirmed','active') and tstzrange(b.pickup_at,b.return_at,'[)') && tstzrange(p_pickup_at,p_return_at,'[)')) then raise exception 'This vehicle is already booked for the selected dates'; end if;
 v_days:=greatest(1,ceil(extract(epoch from(p_return_at-p_pickup_at))/86400.0)::integer);
 insert into public.bookings(user_id,vehicle_id,pickup_at,return_at,pickup_location,return_location,days,daily_rate,subtotal,security_deposit,total_amount,status,payment_method)
 values(auth.uid(),v_vehicle.id,p_pickup_at,p_return_at,coalesce(nullif(p_pickup_location,''),v_vehicle.pickup_location),coalesce(nullif(p_return_location,''),v_vehicle.pickup_location),v_days,v_vehicle.daily_rate,v_days*v_vehicle.daily_rate,v_vehicle.security_deposit,(v_days*v_vehicle.daily_rate)+v_vehicle.security_deposit,case when p_payment_method='cod' then 'confirmed' else 'pending_payment' end,p_payment_method)
 returning * into v_booking;
 if p_payment_method='cod' then insert into public.payments(booking_id,user_id,amount,method,status) values(v_booking.id,auth.uid(),v_booking.total_amount,'cod','pay_on_pickup');
 elsif p_payment_method='razorpay' then insert into public.payments(booking_id,user_id,amount,method,status,provider) values(v_booking.id,auth.uid(),v_booking.total_amount,'razorpay','pending','razorpay'); end if;
 return v_booking;
end; $$;
revoke all on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) from public,anon;
grant execute on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) to authenticated;
