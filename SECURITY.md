# Security Policy

We take security seriously. NexaTerm handles SSH keys, host credentials
and terminal I/O — a vulnerability here can compromise every host a user
connects to. If you think you have found one, read this document before
filing a public issue.

## Supported versions

| Version | Supported |
|---------|-----------|
| 0.1.x   | Yes (current) |
| < 0.1   | No  |

We currently ship a single supported release line. Once 1.0 lands, we will
maintain security fixes for the previous minor version for at least six
months after a new minor release.

## Reporting a vulnerability

**Do not open a public GitHub issue for security reports.**

Please email:

- **dominikschenkel.business@gmail.com**
- Subject line: `[SECURITY] <short summary>`
- PGP: a key will be published at `https://keys.openpgp.org` (search the
  email address above) before the first stable release. Until then, mark
  the email `Confidential` and avoid pasting exploits in the body — link
  to a private gist or attach an encrypted archive.

You should receive an acknowledgement within **72 hours**. If you do not,
please re-send; email can fail silently.

### What to include

- Affected platform(s) — iOS, iPadOS, Android, backend.
- Version or commit SHA.
- Reproduction steps or a proof-of-concept.
- Impact assessment (what can an attacker do?).
- Any suggested mitigation.

### What to expect

- **T+0** — you send the report.
- **T+72h** — we acknowledge.
- **T+14d** — we share an initial assessment and a rough remediation
  timeline.
- **T+≤90d** — we ship a fix and publish a GitHub Security Advisory. You
  will be credited in the advisory unless you prefer to remain anonymous.

We follow a **90-day coordinated disclosure** embargo. If we cannot ship a
fix within 90 days we will tell you why and agree on an extension in
writing. After the embargo expires you are free to disclose publicly.

## Scope

In scope:

- The mobile apps under `apps/ios/` and `apps/android/`.
- The optional self-hosted backend under `backend/`.
- The shared TypeScript packages under `packages/`.
- The CI workflows under `.github/workflows/`.

Out of scope:

- Vulnerabilities in third-party dependencies that we do not vendor. Please
  report those to the upstream project directly. Once they publish a fix
  we will bump the dependency.
- Social-engineering attacks against the maintainer.
- Physical attacks against a user's unlocked device.

## Safe-harbour

We will not pursue legal action against researchers who:

- Make a good-faith effort to avoid privacy violations, data destruction
  and service disruption.
- Do not exfiltrate data beyond the minimum needed to prove the issue.
- Give us reasonable time to remediate before public disclosure.

## Credits

Researchers who report valid, previously undisclosed issues will be listed
in the release notes (opt-in) and in the relevant GitHub Security Advisory.
