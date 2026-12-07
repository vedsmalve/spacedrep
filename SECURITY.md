# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in **SpacedRep** (for example, in local data storage, JSON backup import validation, or the GitHub Releases APK update/checksum verification flow), please report it responsibly:

- **Email:** [vedsmalve@yahoo.com](mailto:vedsmalve@yahoo.com)
- **Subject:** `[SECURITY] SpacedRep Vulnerability Report`

Please **do not** open a public GitHub issue for unpatched security vulnerabilities.

## Security Architecture Highlights

- **Offline-First Storage:** Study topics and review logs reside locally in Room SQLite (`spacedrep.db`).
- **HTTPS-Only Networking:** `network_security_config.xml` disallows cleartext HTTP traffic (`cleartextTrafficPermitted="false"`).
- **Direct APK Update Verification:** Updates fetched from GitHub Releases verify `applicationId`, `versionCode`, `minimumSupportedSdk`, SHA-256 checksums, and Android's package installer signature verification before prompting the user.
- **No Embedded Credentials:** No API tokens, passwords, or release keystores are stored in the repository.
