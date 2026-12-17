# Alex + Hope Studio: 2035 Control Plane

## Product shape
- **Alex Android app:** voice-first operator, local privacy controls, action previews, device authentication, emergency stop.
- **Hope Studio:** browser-backed control room for projects, agents, tasks, approvals, audit history, and customer work.
- **Backend:** the source of truth for identity, permissions, task state, and audit events. The Android app must never connect directly to a privileged database role.

## Operating loop
1. Understand the request and identify ambiguity.
2. Build a structured plan with dependencies and expected outcomes.
3. Classify each proposed action.
4. Check permissions, approval state, and authentication requirements.
5. Execute only permitted actions.
6. Verify the result from the destination system.
7. Record the outcome and any error in the task ledger.

## Action levels
- Read-only: may run after the user enables the relevant capability.
- Reversible local actions: may run autonomously when explicitly enabled.
- External writes: require a preview and explicit approval for each action.
- Sensitive or irreversible actions: require explicit approval plus Android biometric/device credential.
- Emergency Stop: cancels active local listening and blocks new action execution until the user deliberately re-enables it.

Voice matching is a wake-up convenience only. It is not authentication and cannot approve payments, publishing, customer messages, account changes, or other sensitive operations.

## Continuity
Long-running tasks must be represented as backend task records with owner, status, timestamps, progress evidence, cancellation state, and audit trail. Android foreground services may be used only for visible, user-enabled work and must obey platform restrictions. The UI must distinguish queued, running, waiting for approval, completed, failed, and cancelled states.

## Integrations
- Hope Studio integration remains disabled until a real user-scoped API and OAuth flow are implemented and tested.
- Facebook integration must use official Meta authorization and granted Page permissions. Group posting is only available where Meta permits it.
- No passwords, provider API keys, service-role keys, or admin tokens may be embedded in the APK.
- AI providers are accessed through a protected backend. Model output is untrusted input and cannot bypass the action gate.

## Current implementation status
This document is the target architecture. It does not claim that background wake listening, superintelligence, Facebook control, or a live Alex-to-Hope API is already implemented.
