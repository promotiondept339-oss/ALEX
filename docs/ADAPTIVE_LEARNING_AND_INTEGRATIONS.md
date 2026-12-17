# Alex: Adaptive Learning and App Integrations

## Product requirement
Alex should become more useful over time while the user remains in control.

## Approved learning
- Store only preferences and facts the user explicitly asks Alex to remember, plus feedback the user chooses to save.
- Provide review, correction, export, and delete controls in the app.
- Keep personal memory local by default. If cloud sync is added, explain what is sent and request opt-in first.
- Do not train or fine-tune a model on private conversations automatically.
- Alex may suggest improvements, but cannot rewrite its own source code, grant itself permissions, disable safeguards, or install software without the user's explicit approval.

## App discovery and actions
- Android can list launchable apps using launcher-intent queries. This is not unrestricted access to every installed package or its private data.
- Each integration must use the app's documented Android intent, share API, or authenticated provider API.
- Ask separately before enabling notification access, accessibility services, contacts, files, microphone, or other sensitive permissions.
- Show the exact action and target before consequential actions. Require confirmation before sending, posting, deleting, purchasing, or changing account settings.
- Apps installed later can appear in supported-app discovery, but integration support depends on Android and each app's available interfaces.

## Hope Studio
- Keep Hope Studio separate from Alex's Android app and backend.
- Alex may manage Hope Studio only through a dedicated authenticated API with scoped permissions.
- Never embed API keys, passwords, or long-lived secrets in the APK or source repository.
- Use short-lived tokens, server-side authorization, audit logs, and explicit confirmation for writes.
- The integration remains inactive until Hope Studio exposes and tests the required API endpoints.

## Delivery stages
1. Foundation: Android app, Bangla/English tap-to-talk, speech output.
2. User-controlled memory and app discovery.
3. Permission-based notification summaries and supported app intents.
4. Secure Hope Studio API integration.
5. Online AI through a protected backend; optional offline basic commands.
6. Background wake phrase only after feasibility, battery, and privacy testing. Never promise continuous listening until proven on the target phone.
