# Razorpay setup for RoadReady

The production frontend is hosted on Vercel and uses Supabase Auth, PostgreSQL, RLS, and Supabase Edge Functions. Razorpay credentials must stay in Supabase Edge Function secrets. Never add a Razorpay secret to a `VITE_*` variable or browser code.

## 1. Create a Razorpay account

1. Create or access a Razorpay merchant account.
2. Complete the required business and KYC checks.
3. Start in Test Mode.
4. Generate a Test Key ID and Test Key Secret.

Do not enable live mode until test payments, webhook reconciliation, refunds, and settlement checks pass.

## 2. Add Supabase Edge Function secrets

Open Supabase Dashboard → Project Settings → Edge Functions → Secrets.

Set these values:

- `RAZORPAY_KEY_ID`: Test or Live Key ID.
- `RAZORPAY_KEY_SECRET`: matching Test or Live Key Secret.
- `RAZORPAY_WEBHOOK_SECRET`: a strong webhook signing secret created for this endpoint.
- `APP_ORIGIN`: `https://vehicle-rental-management-system-samarth-3d1c.vercel.app`.

Supabase supplies `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` to deployed Edge Functions. Do not copy the service-role key into the frontend.

## 3. Configure Razorpay webhook

Webhook URL:

`https://ihjrylyttwmmycygudfv.supabase.co/functions/v1/razorpay-webhook`

Use the same webhook secret as `RAZORPAY_WEBHOOK_SECRET`.

Subscribe to:
- `payment.captured`
- `payment.failed`
- `order.paid`

The webhook verifies the HMAC signature against the raw request body and deduplicates events using Razorpay's event ID. Only a captured payment with the expected INR amount can confirm a booking.

## 4. Enable the checkout UI

After Test Mode secrets are saved and the webhook is configured, set the Vercel project environment variable:

- Name: `VITE_RAZORPAY_ENABLED`
- Value: `true`
- Target: Production and Preview as appropriate.

Redeploy the Vercel project. The frontend will show Razorpay checkout only when this flag is true. Otherwise, Cash on Delivery remains available.

## 5. Test before Live Mode

Use a test customer and test vehicle. Verify all of these:

- A booking creates a pending payment record.
- The server creates the Razorpay order. The amount matches the booking total in paise.
- A valid checkout signature is accepted.
- A modified or invalid signature is rejected.
- A payment failure does not confirm the booking.
- A captured payment confirms the booking through verified server processing.
- A forged webhook is rejected.
- A duplicate webhook event does not process twice.
- A customer cannot read another customer's booking or payment.
- A customer cannot change booking price, status, payment method, or payment records.
- A failed or abandoned payment leaves the booking pending and does not claim that money was collected.

Do not use real customer money for this test.

## 6. Live launch requirements

Before changing Test Mode credentials to Live Mode:

- Complete merchant KYC and bank settlement configuration.
- Configure the Live webhook URL and a separate Live webhook secret.
- Confirm automatic capture settings in Razorpay.
- Test a low-value live payment and refund with explicit business approval.
- Confirm the refund and settlement appear in the Razorpay dashboard and bank account.
- Set `VITE_RAZORPAY_ENABLED=true` only after the live secrets and webhook are ready.

## Payment implementation

- `create-booking`: validates the customer session and calls the server-only atomic booking function.
- `razorpay-create-order`: authenticated customer, booking ownership, server-side order creation.
- `razorpay-verify-payment`: checkout signature verification and provider API status check.
- `razorpay-webhook`: raw-body HMAC verification, duplicate-event protection, payment capture reconciliation.
- The browser never receives the Razorpay Key Secret or Supabase service-role key.

## Known scope limits

This initial integration does not yet implement automatic refunds, partial refunds, chargeback/dispute workflows, settlement reconciliation, GST invoice generation, or a payment retry dashboard. Add and test those before a full commercial launch.
