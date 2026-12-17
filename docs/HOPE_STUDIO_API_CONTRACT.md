# Hope Studio integration contract (proposal)

This document describes a future integration; it does not mean the API currently exists or is connected.

## Separation
Alex and Hope Studio remain separate applications and repositories. Alex calls a Hope Studio backend over HTTPS. It must not connect directly to Hope Studio's database or reuse private admin credentials.

## Suggested API capabilities
- `GET /v1/alex/capabilities` — return the actions this user is allowed to perform.
- `GET /v1/alex/projects` — list projects visible to the authenticated user.
- `POST /v1/alex/designs/preview` — create a non-published preview from a validated brief.
- `POST /v1/alex/designs/{id}/changes` — propose an edit and return a preview.
- `POST /v1/alex/jobs` — start an approved build/export job.
- `GET /v1/alex/jobs/{id}` — check job status and retrieve output links.

## Security requirements
- OAuth 2.0 / OIDC or equivalent user-scoped authentication; short-lived access tokens.
- Server-side authorization on every request; never trust app-supplied role claims.
- Scopes such as `projects:read`, `designs:preview`, and `jobs:create`.
- Preview-first workflow. Publishing, deleting, billing, inviting users, or changing account settings requires a separate confirmation and server-side permission check.
- Audit records for all writes, with actor, action, target, and timestamp.
- Rate limits, input validation, and safe file handling.
- No API secrets in Android resources, BuildConfig, source control, or APK.

## Activation checklist
- Implement and deploy the endpoints in the Hope Studio backend.
- Configure an approved OAuth client and redirect flow.
- Test with a non-production Hope Studio project.
- Verify permission denial, token expiry, and audit logging.
- Only then enable the integration toggle in Alex.
