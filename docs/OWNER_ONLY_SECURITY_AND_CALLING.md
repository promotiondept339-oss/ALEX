# Alex Owner-Only Security and Calling Requirements

## Product decision
Alex is a personal, single-owner assistant. Do not build Alex-to-Alex calling, public user registration, or a multi-user social network.

## Owner-only access model
- Enrol one owner identity through a secure setup flow.
- Bind the active installation to an owner account and an approved device registration.
- Do not treat voice similarity as authentication. Voice may wake the assistant, but protected actions require Android biometric/device credential and server-side session authorization.
- Require re-authentication after logout, device change, suspicious activity, or expiry of the protected session.
- Keep private memory encrypted at rest and scope all backend records to the authenticated owner.
- Never embed passwords, provider secrets, service-role keys, or long-lived bearer tokens in the APK.

## Unauthorized access response
Do not deliberately crash the app as a security measure. A crash can lose evidence, create denial-of-service conditions, and is not an access-control boundary. Fail closed instead:
1. Immediately lock the UI and stop pending sensitive actions.
2. Cancel active voice capture and clear transient sensitive content from memory where practical.
3. Reject API requests unless the owner session and device authorization are valid.
4. Record a minimal security event without storing passwords, tokens, or private message contents.
5. Notify the owner after a secure channel is available.
6. Offer owner-controlled session revocation and recovery.

## APK sharing and copying
An APK file can be copied; an app cannot reliably prevent the file itself from being shared. Security must be enforced after installation through owner authentication, device registration, encrypted data, backend authorization, and short-lived revocable sessions. A copied APK must not inherit the original installation's secrets or session.

## Android privacy hardening
- Use Android FLAG_SECURE on sensitive screens where compatible, to reduce screenshots and recent-app previews.
- Exclude sensitive content from notifications and logs.
- Use Android Keystore-backed encryption.
- Avoid hidden recording or hidden background microphone access. Any listening service must be user-enabled, visible, and stoppable.
- Apply rate limits and progressive lockouts to repeated failed authentication attempts; provide a secure recovery route to avoid permanent owner lockout.

## Calling requirement
The selected calling direction is internet-to-ordinary-phone calling, not Alex-to-Alex calling. Use a legitimate VoIP provider and an assigned/verified caller ID or business number. Do not spoof caller ID or promise anonymous PSTN calling. Provider availability, verification, fees, and Bangladesh calling rules must be checked before selecting an integration.

## Implementation status
This document records the product/security requirements only. It is not yet implemented in the Android app or backend. The next implementation step is to add owner enrollment, device registration, fail-closed session checks, and tests before enabling any calling provider.

## Alex Calling Module — implementation boundary

### Supported product behaviour
- Support two calling paths: free internet app-to-app calling when both parties use the same supported service, and low-cost calls to Bangladesh mobile/landline numbers through a legitimate, connected provider.
- Do not build Alex-to-Alex calling, caller-ID spoofing, anonymous PSTN calling, SIM-box functions, carrier-billing bypass, or network cracking.
- Show a cost estimate and provider/rate caveats before any paid call.
- Require owner approval for every paid call. Emergency Stop blocks all call initiation.
- Track call duration and provider-reported charges where a supported provider interface makes that data available. Do not fabricate call records or claim an estimate is an actual billed amount.
- Keep contact permissions, microphone access, call history, and any provider credentials protected. Never store provider passwords in the APK.

### Initial Bangladesh provider planning snapshot
- Alaap Cloud individual published snapshot: BDT 100/month, 250 domestic minutes, then BDT 0.35/minute; VAT applies. Confirm current eligibility, rates, setup requirements, and provider integration options before activation.
- Link3 IPTSP published snapshot: BDT 0.30–0.40/minute for domestic mobile/landline calls, plus VAT; line fees and eligibility must be confirmed. Link3-to-Link3 IP calls are advertised as free.
- These are planning references, not a live tariff feed or a guarantee of service availability. Keep rates configurable and mark them unverified until rechecked with the provider.

### Implementation status
- Added a Kotlin calling planner that estimates costs, prefers a supported free app-to-app route when explicitly confirmed, and requires paid-call approval.
- Provider records start disconnected. The planner does not make calls, authenticate to providers, or claim that a provider is integrated.
- A real PSTN integration still requires provider-approved API/SIP documentation, account setup by the account holder, secure backend credential storage, Android call UI/permissions, and end-to-end tests. Do not enable paid calling until those gates pass.
