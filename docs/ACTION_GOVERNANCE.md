# Action governance

The Kotlin policy engine in `AlexActionGovernance.kt` is a local decision gate, not an execution engine.

Required controls before connecting real actions:
- Server-side permission checks for every request.
- User-scoped, short-lived authentication tokens.
- Approval bound to a specific action payload, target, and expiry.
- Idempotency keys to prevent duplicate publishing or messaging.
- Audit event for requested, approved, executed, failed, and cancelled states.
- Result verification from the destination system.
- Emergency Stop must cancel or block work wherever cancellation is supported.
- Never treat voice recognition as a security factor.
