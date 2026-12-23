-- RoadReady initial Supabase schema. Applied to project ihjrylyttwmmycygudfv.
create extension if not exists pgcrypto;
create table if not exists public.profiles (
 id uuid primary key references auth.users(id) on delete cascade,
 full_name text, phone text, city text not null default 'Bengaluru',
 role text not null default 'customer' check(role in ('customer','admin')),
 marketing_opt_in boolean not null default false,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create table if not exists public.vehicles (
 id uuid primary key default gen_random_uuid(), slug text not null unique,
 name text not null, brand text not null, model text not null,
 category text not null check(category in ('car','bike','scooter')),
 description text not null default '', image_url text,
 daily_rate numeric(10,2) not null check(daily_rate>0),
 security_deposit numeric(10,2) not null default 0 check(security_deposit>=0),
 fuel_type text not null default 'Petrol', transmission text, seats integer, engine_cc integer,
 city text not null default 'Bengaluru', pickup_location text not null default 'Indiranagar, Bengaluru',
 registration_year integer, rating numeric(2,1) not null default 4.5 check(rating between 0 and 5),
 total_reviews integer not null default 0, is_active boolean not null default true,
 featured boolean not null default false, created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists vehicles_active_category_idx on public.vehicles(is_active,category,daily_rate);
create index if not exists vehicles_city_idx on public.vehicles(city);
create table if not exists public.bookings (
 id uuid primary key default gen_random_uuid(),
 booking_code text not null unique default('VR'||upper(substr(encode(gen_random_bytes(6),'hex'),1,10))),
 user_id uuid not null references auth.users(id) on delete cascade,
 vehicle_id uuid not null references public.vehicles(id),
 pickup_at timestamptz not null, return_at timestamptz not null,
 pickup_location text not null, return_location text not null,
 days integer not null check(days>0), daily_rate numeric(10,2) not null check(daily_rate>0),
 subtotal numeric(10,2) not null check(subtotal>=0), security_deposit numeric(10,2) not null default 0,
 total_amount numeric(10,2) not null check(total_amount>=0),
 status text not null default 'pending_payment' check(status in ('pending_payment','confirmed','active','completed','cancelled')),
 payment_method text check(payment_method in ('upi_demo','cod')), notes text,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 constraint booking_dates_valid check(return_at>pickup_at)
);
create index if not exists bookings_user_created_idx on public.bookings(user_id,created_at desc);
create index if not exists bookings_vehicle_dates_idx on public.bookings(vehicle_id,pickup_at,return_at);
create table if not exists public.payments (
 id uuid primary key default gen_random_uuid(), booking_id uuid not null references public.bookings(id) on delete cascade,
 user_id uuid not null references auth.users(id) on delete cascade, amount numeric(10,2) not null check(amount>=0),
 method text not null check(method in ('upi_demo','cod')),
 status text not null default 'pending' check(status in ('pending','simulated_success','pay_on_pickup','failed','refunded')),
 provider_reference text, created_at timestamptz not null default now()
);
create index if not exists payments_user_idx on public.payments(user_id,created_at desc);
create table if not exists public.email_events (
 id uuid primary key default gen_random_uuid(), user_id uuid references auth.users(id) on delete set null,
 email text not null, event_type text not null, status text not null default 'queued' check(status in ('queued','sent','failed')),
 provider_message_id text, created_at timestamptz not null default now()
);
alter table public.profiles enable row level security;
alter table public.vehicles enable row level security;
alter table public.bookings enable row level security;
alter table public.payments enable row level security;
alter table public.email_events enable row level security;
drop policy if exists "profiles select own" on public.profiles;
create policy "profiles select own" on public.profiles for select to authenticated using((select auth.uid())=id);
drop policy if exists "profiles update own" on public.profiles;
create policy "profiles update own" on public.profiles for update to authenticated using((select auth.uid())=id) with check((select auth.uid())=id and role='customer');
drop policy if exists "profiles insert own" on public.profiles;
create policy "profiles insert own" on public.profiles for insert to authenticated with check((select auth.uid())=id and role='customer');
drop policy if exists "active vehicles public read" on public.vehicles;
create policy "active vehicles public read" on public.vehicles for select to anon,authenticated using(is_active=true);
drop policy if exists "admin manages vehicles" on public.vehicles;
create policy "admin manages vehicles" on public.vehicles for all to authenticated using((select auth.jwt()->'app_metadata'->>'role')='admin') with check((select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "bookings read own" on public.bookings;
drop policy if exists "admin reads all bookings" on public.bookings;
drop policy if exists "bookings read own or admin" on public.bookings;
create policy "bookings read own or admin" on public.bookings for select to authenticated using((select auth.uid())=user_id or (select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "bookings update own pending" on public.bookings;
drop policy if exists "admin updates bookings" on public.bookings;
drop policy if exists "bookings update own pending or admin" on public.bookings;
create policy "bookings update own pending or admin" on public.bookings for update to authenticated
using(((select auth.uid())=user_id and status in ('pending_payment','confirmed')) or (select auth.jwt()->'app_metadata'->>'role')='admin')
with check(((select auth.uid())=user_id and status in ('pending_payment','confirmed','cancelled')) or (select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "payments read own" on public.payments;
drop policy if exists "admin reads all payments" on public.payments;
drop policy if exists "payments read own or admin" on public.payments;
create policy "payments read own or admin" on public.payments for select to authenticated using((select auth.uid())=user_id or (select auth.jwt()->'app_metadata'->>'role')='admin');
drop policy if exists "email events read own" on public.email_events;
create policy "email events read own" on public.email_events for select to authenticated using((select auth.uid())=user_id);
grant select on public.vehicles to anon,authenticated;
grant select,insert,update on public.profiles to authenticated;
grant select,insert,update on public.bookings to authenticated;
grant select,insert on public.payments to authenticated;
grant select on public.email_events to authenticated;

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path='' as $$
begin
 insert into public.profiles(id,full_name,marketing_opt_in)
 values(new.id,coalesce(new.raw_user_meta_data->>'full_name',''),coalesce((new.raw_user_meta_data->>'marketing_opt_in')::boolean,false))
 on conflict(id) do update set full_name=excluded.full_name,marketing_opt_in=excluded.marketing_opt_in;
 return new;
end; $$;
revoke all on function public.handle_new_user() from public,anon,authenticated;
drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users for each row execute function public.handle_new_user();

create or replace function public.create_booking(p_vehicle_id uuid,p_pickup_at timestamptz,p_return_at timestamptz,p_pickup_location text default null,p_return_location text default null,p_payment_method text default 'upi_demo')
returns public.bookings language plpgsql security definer set search_path=public,pg_temp as $$
declare v_vehicle public.vehicles%rowtype; v_days integer; v_booking public.bookings%rowtype;
begin
 if auth.uid() is null then raise exception 'You must sign in to book a vehicle'; end if;
 if p_return_at<=p_pickup_at then raise exception 'Return time must be after pickup time'; end if;
 if p_pickup_at<=now() then raise exception 'Pickup must be in the future'; end if;
 if p_payment_method not in ('upi_demo','cod') then raise exception 'Unsupported payment method'; end if;
 perform pg_advisory_xact_lock(hashtextextended(p_vehicle_id::text,0));
 select * into v_vehicle from public.vehicles where id=p_vehicle_id and is_active=true;
 if not found then raise exception 'Vehicle is not available'; end if;
 if exists(select 1 from public.bookings b where b.vehicle_id=p_vehicle_id and b.status in ('pending_payment','confirmed','active') and tstzrange(b.pickup_at,b.return_at,'[)') && tstzrange(p_pickup_at,p_return_at,'[)')) then raise exception 'This vehicle is already booked for the selected dates'; end if;
 v_days:=greatest(1,ceil(extract(epoch from(p_return_at-p_pickup_at))/86400.0)::integer);
 insert into public.bookings(user_id,vehicle_id,pickup_at,return_at,pickup_location,return_location,days,daily_rate,subtotal,security_deposit,total_amount,status,payment_method)
 values(auth.uid(),v_vehicle.id,p_pickup_at,p_return_at,coalesce(nullif(p_pickup_location,''),v_vehicle.pickup_location),coalesce(nullif(p_return_location,''),v_vehicle.pickup_location),v_days,v_vehicle.daily_rate,v_days*v_vehicle.daily_rate,v_vehicle.security_deposit,(v_days*v_vehicle.daily_rate)+v_vehicle.security_deposit,case when p_payment_method='cod' then 'confirmed' else 'pending_payment' end,p_payment_method)
 returning * into v_booking;
 if p_payment_method='cod' then insert into public.payments(booking_id,user_id,amount,method,status) values(v_booking.id,auth.uid(),v_booking.total_amount,'cod','pay_on_pickup'); end if;
 return v_booking;
end; $$;
revoke all on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) from public,anon;
grant execute on function public.create_booking(uuid,timestamptz,timestamptz,text,text,text) to authenticated;

create or replace function public.complete_demo_payment(p_booking_id uuid)
returns public.payments language plpgsql security definer set search_path=public,pg_temp as $$
declare v_booking public.bookings%rowtype; v_payment public.payments%rowtype;
begin
 if auth.uid() is null then raise exception 'You must sign in'; end if;
 select * into v_booking from public.bookings where id=p_booking_id and user_id=auth.uid() for update;
 if not found then raise exception 'Booking not found'; end if;
 if v_booking.payment_method<>'upi_demo' or v_booking.status<>'pending_payment' then raise exception 'This booking is not awaiting demo payment'; end if;
 update public.bookings set status='confirmed',updated_at=now() where id=v_booking.id;
 insert into public.payments(booking_id,user_id,amount,method,status,provider_reference)
 values(v_booking.id,auth.uid(),v_booking.total_amount,'upi_demo','simulated_success','DEMO-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12))) returning * into v_payment;
 return v_payment;
end; $$;
revoke all on function public.complete_demo_payment(uuid) from public,anon;
grant execute on function public.complete_demo_payment(uuid) to authenticated;

create or replace function public.cancel_booking(p_booking_id uuid)
returns public.bookings language plpgsql security definer set search_path=public,pg_temp as $$
declare v_booking public.bookings%rowtype;
begin
 if auth.uid() is null then raise exception 'You must sign in'; end if;
 update public.bookings set status='cancelled',updated_at=now() where id=p_booking_id and user_id=auth.uid() and status in ('pending_payment','confirmed') and pickup_at>now() returning * into v_booking;
 if not found then raise exception 'Booking cannot be cancelled'; end if;
 return v_booking;
end; $$;
revoke all on function public.cancel_booking(uuid) from public,anon;
grant execute on function public.cancel_booking(uuid) to authenticated;
