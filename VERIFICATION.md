# Lab 02 verification

Checked on 24 December 2026 in a Linux development environment using Java 17.0.21.1, Maven 3.9.11, Spring Boot 4.1.2 and PostgreSQL 16.4.

| Check | Result |
|---|---|
| Maven clean install (Java 17 target) | BUILD SUCCESS |
| JUnit integration test (H2 in-memory) | 1 passed, 0 failures, 0 errors, 0 skipped |
| Actual HTTP API against PostgreSQL | 67 checks passed |
| Stop and restart Spring Boot with the same PostgreSQL database | 6 checks passed |
| H2 file-based local-test profile | Started, database file created, GET /api/profiles returned [] |
| Maven wrapper on Linux | Maven 3.9.11 and Java 17 reported successfully |
| Postman collection | Valid JSON with 18 requests; not executed through Postman |

The API test covers all 13 required endpoints: both modules create, list, retrieve, replace, patch and search, plus listing by owner. It also checks response DTO fields, generated IDs, email conflicts, mixed-case whole-tag search, duplicate tag normalization, empty results, missing records/owners, invalid input, full PUT replacement, PATCH preservation, explicit null handling and owner reassignment.

The restart test fetched the same saved profile and listing and verified the owner lookup after restarting the application, without changing the database.

Final test command output:

```text
[INFO] Compiling 18 source files with javac [debug parameters release 17]
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
All 67 API checks passed. Restart the server and run again with --after-restart.
All 6 restart checks passed.
```

Windows and the actual VS Code installation were not available for direct validation. The Windows Maven wrapper is included, and README.md contains the PowerShell commands to reproduce the checks. No GitHub repository has been created, pushed or submitted from this environment.
