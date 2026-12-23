# RoadReady production security notes

## Current architecture

The Vercel production frontend uses Supabase directly for Auth and the Data API. Supabase Edge Functions handle Razorpay server operations. The Spring Boot application in this repository is a separate implementation and is not currently connected to the deployed Vercel frontend.

## Applied database hardening

- Revoked broad table and sequence grants from anon, authenticated, and PUBLIC.
- Granted public vehicle reads only.
- Restricted customer booking access to SELECT; booking writes use controlled RPC functions.
- Restricted payment access to SELECT; payment writes use trusted server functions.
- Restricted profile updates to full_name, phone, city, and marketing_opt_in. Customers cannot update role.
- Removed direct customer booking UPDATE policy.
- Added an admin-only booking status RPC with server-side role validation and payment confirmation guard.
- Split vehicle read and admin write policies.
- Added payment webhook event storage with RLS and no client access.
- Added indexes for payment and email-event foreign keys.
- Disabled the demo payment RPC for authenticated users.
- Set fixed search paths on privileged booking functions.

## Security checks performed

The following database privilege checks passed:

- anon cannot read bookings.
- authenticated customers cannot update bookings directly.
- authenticated customers cannot insert or update payments directly.
- customers cannot update their profile role.
- customers can update their own profile name.
- anon cannot read payment webhook events.

## Remaining dashboard configuration

These items require an owner to change settings in Supabase or the payment provider:

- Set a minimum password length of at least 12 characters and require mixed character classes in Authentication → Sign In / Providers → Email. The registration form enforces 12 characters. Set the Supabase server-side minimum to 12 as well so direct API requests cannot bypass the frontend.
- Leaked-password protection is not available on the current Free plan. It requires Supabase Pro or above; upgrade only if this control is required.
- Confirm email verification is required.
- Set the Site URL and allowed redirect URLs to the production domain.
- Set confirmation and recovery link expiry to 3600 seconds or less.
- Configure custom SMTP before sending production email at scale.
- Enable MFA for Supabase account owners and GitHub.
- Enable database SSL enforcement and network restrictions where operationally suitable.
- Review organization membership and owner access.
- Configure Razorpay secrets and webhook in Test Mode first.

## Remaining engineering work

- The privileged booking function is not executable by customer JWTs. The Edge Function validates the user and passes the authenticated user ID to the server-only SQL function.
- Administrator access to bookings, payments, and fleet management requires a trusted `app_metadata.role=admin` claim and MFA assurance level `aal2`. Admin accounts must enroll in Supabase TOTP MFA.
- A pgTAP permission/RLS suite is now in `supabase/tests/security_permissions.sql`; 24 checks passed against the live database. Wire this test into CI so future changes run it automatically.
- Add auth abuse and booking rate limits.
- Add payment refunds, disputes, and settlement reconciliation.
- Configure and verify Razorpay Test Mode secrets before enabling checkout. The current production feature flag is deliberately false.
- Add audit logs for admin actions.
- Add pending booking expiry and safe payment-reconciliation logic.
- Add observability alerts for webhook failures and repeated payment attempts.
- Perform browser-based end-to-end tests with customer and admin accounts.
- Run dependency, secret, and static security scans on every pull request.

## References

- Supabase production security checklist: https://supabase.com/docs/guides/security/production-checklist
- Supabase RLS guide: https://supabase.com/docs/guides/database/postgres/row-level-security
- Supabase shared responsibility: https://supabase.com/docs/guides/deployment/shared-responsibility-model
- OWASP API Security Top 10: https://owasp.org/API-Security/editions/2023/en/0x11-t10/
- OWASP Webhook Security: https://cheatsheetseries.owasp.org/cheatsheets/Webhook_Security_Cheat_Sheet.html
- Razorpay Standard Checkout: https://razorpay.com/docs/payments/payment-gateway/web-integration/standard/integration-steps/
- Razorpay Webhooks: https://razorpay.com/docs/webhooks/
