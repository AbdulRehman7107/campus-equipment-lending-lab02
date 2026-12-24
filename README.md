# Campus Equipment Lending - Lab 02

Spring Boot REST API for lending desk profiles and equipment listings. Each listing belongs to one desk. Lab 02 does not include borrowing, date availability or login yet.

## Run locally (Windows / VS Code)

Requirements: Java 17 or newer, PostgreSQL, VS Code with Extension Pack for Java. The Maven wrapper downloads Maven for you.

1. Open this project's folder (the one containing pom.xml) in VS Code.
2. Start PostgreSQL. In pgAdmin, open Query Tool for the postgres database. Run these separately if the role and database don't exist already. Use your own password.

   ```sql
   CREATE ROLE campus_user LOGIN PASSWORD 'replace_with_your_password';
   CREATE DATABASE campus_equipment_lending OWNER campus_user;
   ```

3. Open PowerShell in VS Code. Set the database settings for the current terminal:

   ```powershell
   $env:DB_USER="campus_user"
   $env:DB_PASSWORD="your_actual_password"
   $env:DB_URL="jdbc:postgresql://localhost:5432/campus_equipment_lending"
   .\mvnw.cmd clean install
   .\mvnw.cmd spring-boot:run
   ```

   The application runs on http://localhost:8080. Hibernate creates/updates the tables. The password is not stored in the repository.

4. To run without PostgreSQL only for local practice, stop the server first, then use:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local-test"
   ```

   This profile uses a persistent H2 database under data/. PostgreSQL is the default. Do not change the database profile between the initial and restart checks.

## Endpoints

| Method | Profiles | Listings |
|---|---|---|
| POST | /api/profiles | /api/listings |
| GET | /api/profiles | /api/listings |
| GET | /api/profiles/{id} | /api/listings/{id} |
| PUT | /api/profiles/{id} | /api/listings/{id} |
| PATCH | /api/profiles/{id} | /api/listings/{id} |
| GET | /api/profiles/search?tag=media | /api/listings/search?tag=camera |
| GET | - | /api/listings/by-owner/{ownerId} |

Create returns 201, reads and updates return 200. Invalid input returns 400, missing records/owners return 404 and duplicate desk email returns 409. Searches/lists without matches return [].

## Sample requests

POST /api/profiles

```json
{
  "name": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "description": "Camera and audio equipment",
  "tags": ["media"]
}
```

The response also includes the generated `id`. Use that value as ownerId in the next request.

POST /api/listings

```json
{
  "name": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "tags": ["camera"],
  "ownerId": 1
}
```

Replace 1 with the actual profile ID. Try GET /api/profiles/search?tag=MEDIA, GET /api/listings/search?tag=Camera and GET /api/listings/by-owner/1. For PUT send the full request body again with the changed fields. For PATCH send only the fields you want to change.

PATCH /api/listings/{id}

```json
{
  "description": "Mirrorless kit with two batteries"
}
```

## DTO and entity decisions

- Both resources have separate create, replace, patch and response DTOs. Create/replace accept all editable fields, but not the generated ID. Response DTOs contain the ID.
- Listings return ownerId rather than serializing the owner's entity. The database stores the many-to-one relationship as a foreign key.
- Tags are stored in their own collection tables. Tags and emails are trimmed and stored in lowercase; duplicate tags are removed. Searches match a whole tag, ignoring case.
- Names, descriptions, emails and tag lists are required on create and PUT. At least one nonblank tag is required. Owner IDs must be positive and refer to an existing profile.
- PATCH treats both omitted fields and explicit JSON null as "leave unchanged". An empty or invalid supplied value is still rejected. PUT replaces the entire editable state and never changes the generated ID.
- Email is unique in the database. The service checks for duplicates (case insensitive), including during updates.
- No request/response exposes a JPA entity. Services map the records to DTOs.

## Verification

Run the unit/integration test through Maven:

```powershell
.\mvnw.cmd test
```

With the application running, open another terminal and run the API test script (Python 3 required; no extra packages):

```powershell
python scripts/check_api.py
```

Stop the app with Ctrl+C, restart using the same database configuration, then run:

```powershell
python scripts/check_api.py --after-restart
```

The script creates its own records with unique emails and tags, verifies all 13 endpoints and saves the IDs in an ignored local file for the restart check. It leaves those test records in the database. If you want to try requests manually, import Campus-Equipment-Lending.postman_collection.json into Postman, run in order or use the endpoint table above.

The JUnit test uses an isolated in-memory H2 database; the API test checks the running application and database. See VERIFICATION.md for the results observed during development.

## Submission

Create a public GitHub repository (required by the form), push this project and verify the exact commit with `git rev-parse HEAD`. Check the repository permissions for your instructor. Submit your own SST details, project name (Campus Equipment Lending), repository URL and the full commit hash in the Lab 02 submission form. Do not include your local database password or generated target/data folders.

If this is a new GitHub repository (create it empty first):

```powershell
git init
git add .
git commit -m "Complete campus equipment lending lab"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPOSITORY.git
git push -u origin main
git rev-parse HEAD
git status
```

Replace the URL with your actual repository. Use the full hash printed by Git, not the short hash.
