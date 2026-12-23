drop function if exists public.create_booking(uuid,timestamptz,timestamptz,text,text,text);
create or replace function public.create_booking(p_user_id uuid,p_vehicle_id uuid,p_pickup_at timestamptz,p_return_at timestamptz,p_pickup_location text default null,p_return_location text default null,p_payment_method text default 'razorpay')
returns public.bookings language plpgsql security definer set search_path='' as $$
declare v_vehicle public.vehicles%rowtype; v_days integer; v_booking public.bookings%rowtype;
begin
 if auth.role() is distinct from 'service_role' then raise exception 'Server booking service required' using errcode='42501'; end if;
 if p_user_id is null then raise exception 'Invalid customer' using errcode='22023'; end if;
 if p_return_at<=p_pickup_at then raise exception 'Return time must be after pickup time' using errcode='22023'; end if;
 if p_pickup_at<=now() then raise exception 'Pickup must be in the future' using errcode='22023'; end if;
 if p_payment_method not in ('cod','razorpay') then raise exception 'Unsupported payment method' using errcode='22023'; end if;
 perform pg_advisory_xact_lock(hashtextextended(p_vehicle_id::text,0));
 select * into v_vehicle from public.vehicles where id=p_vehicle_id and is_active=true;
 if not found then raise exception 'Vehicle is not available'; end if;
 if exists(select 1 from public.bookings b where b.vehicle_id=p_vehicle_id and b.status in ('pending_payment','confirmed','active') and tstzrange(b.pickup_at,b.return_at,'[)') && tstzrange(p_pickup_at,p_return_at,'[)')) then raise exception 'This vehicle is already booked for the selected dates'; end if;
 v_days:=greatest(1,ceil(extract(epoch from(p_return_at-p_pickup_at))/86400.0)::integer);
 insert into public.bookings(user_id,vehicle_id,pickup_at,return_at,pickup_location,return_location,days,daily_rate,subtotal,security_deposit,total_amount,status,payment_method)
 values(p_user_id,v_vehicle.id,p_pickup_at,p_return_at,coalesce(nullif(p_pickup_location,''),v_vehicle.pickup_location),coalesce(nullif(p_return_location,''),v_vehicle.pickup_location),v_days,v_vehicle.daily_rate,v_days*v_vehicle.daily_rate,v_vehicle.security_deposit,(v_days*v_vehicle.daily_rate)+v_vehicle.security_deposit,case when p_payment_method='cod' then 'confirmed' else 'pending_payment' end,p_payment_method)
 returning * into v_booking;
 if p_payment_method='cod' then insert into public.payments(booking_id,user_id,amount,method,status) values(v_booking.id,p_user_id,v_booking.total_amount,'cod','pay_on_pickup');
 else insert into public.payments(booking_id,user_id,amount,method,status,provider) values(v_booking.id,p_user_id,v_booking.total_amount,'razorpay','pending','razorpay'); end if;
 return v_booking;
end; $$;
revoke all on function public.create_booking(uuid,uuid,timestamptz,timestamptz,text,text,text) from public,anon,authenticated;
grant execute on function public.create_booking(uuid,uuid,timestamptz,timestamptz,text,text,text) to service_role;