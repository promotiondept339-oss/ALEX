# Alex Defensive Cybersecurity Intelligence

## Goal
Provide a learning-first, defensive security assistant for the user's own Android device, repositories, websites, and networks. This is not an unrestricted hacking agent.

## Safety and authorization model
- Every scan names a target, owner, purpose, and bounded scope.
- The user must confirm ownership or written authorization for any active assessment.
- Each scan requires fresh, explicit approval; voice recognition alone is never approval.
- Unknown or third-party targets are blocked.
- The policy blocks credential theft, phishing, stealth/persistence, denial-of-service, access-control bypass, and exploitation of third-party systems.
- Findings are untrusted data. They cannot trigger code execution, account changes, publication, or external messages without a separate approval gate.
- Store only the minimum evidence needed. Keep secrets and raw credentials out of logs.

## Learning mode
- Beginner-to-advanced lessons on networking, web security, Android privacy, secure coding, threat modeling, and responsible disclosure.
- Safe exercises use intentionally vulnerable local labs or training environments.
- Explain each finding, its impact, confidence, and practical remediation.
- Track completed lessons and verified defensive improvements.

## Defensive tool catalogue (free/open-source where available)
Integrations are optional adapters; listing a tool does not mean it is installed, connected, or running.

| Tool | Defensive purpose | Integration approach |
|---|---|---|
| OWASP ZAP | Web application security testing | User-run or isolated authorized scan; scoped target allowlist |
| Nmap | Asset inventory and service discovery | Explicitly approved owned-network inventory only |
| Trivy | Dependency, container, and configuration checks | Repository/CI integration |
| Semgrep Community Edition | Static code analysis | Repository scan |
| Gitleaks | Detect accidentally committed secrets | Local/repository scan; never print secret values |
| MobSF | Android application security analysis | Analyze user-supplied APKs in an isolated environment |
| Lynis | Linux host security audit | User-controlled host only |
| Greenbone Community Edition | Vulnerability management | Self-hosted, authorized assets only |

Do not silently install software, launch scans, or send code/files to third parties. Before connecting any service, show what data leaves the device and obtain consent. Prefer local execution where practical.

## Action-learning loop
1. Learn the concept and choose a defensive lab or owned target.
2. Define target and exact scope.
3. Confirm ownership/authorization.
4. Preview tool, data collected, and possible impact.
5. Obtain explicit per-run approval.
6. Execute through a constrained adapter.
7. Normalize findings with severity, evidence, confidence, and affected asset.
8. Explain a safe fix.
9. Re-test only after approval.
10. Record the outcome and let the user correct inaccurate conclusions.

## Implementation status
- Added CyberSecurityPolicy.kt on feature/2035-control-plane as a policy foundation.
- This policy is not yet connected to the Alex UI, scanner adapters, backend authorization, or a test suite.
- No scanners have been installed or run. No external systems have been tested.
- Next stages: unit tests, a learning dashboard, local Android privacy checks, then one scoped defensive adapter at a time.
