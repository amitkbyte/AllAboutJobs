# Clean Feed job tracker

The repository is split into a React UI and a Spring Boot API.

## Run locally

Start the API (Java 21+) after starting MySQL. Generate a signing secret and export your database settings in the same terminal:

```sh
export JWT_SECRET="$(openssl rand -base64 32)"
export DB_URL='jdbc:mysql://localhost:3306/pathway?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='root'
export DB_PASSWORD='your-local-mysql-password'
cd job-application-tracker
mvn spring-boot:run
```

The API listens on `http://localhost:8080` and uses MySQL. Start MySQL locally and create the `pathway` database, or allow the configured account to create it. The default connection targets `localhost:3306` with user `root` and a blank password. Override the connection with the environment variables shown above.

Start the UI in another terminal:

```sh
cd ui
npm install
npm run dev
```

Vite serves the UI at `http://localhost:5173`. UI environment settings live in `ui/.env`; copy `ui/.env.example` to `ui/.env` and change `VITE_API_BASE_URL` for another API origin. Vite loads this file when the UI starts or builds.

## Authentication API

Authentication uses short-lived signed bearer tokens. The UI stores the access token in tab-scoped session storage and sends it in the `Authorization: Bearer <token>` header. Access tokens expire after 15 minutes; logging out removes the token from the current browser tab.

- `POST /api/auth/signup` — `{ "fullName": "Alex Morgan", "email": "alex@example.com", "password": "at-least-8-chars" }`
- `POST /api/auth/login` — `{ "email": "alex@example.com", "password": "at-least-8-chars" }`
- `GET /api/auth/me` — returns the current signed-in user
- `POST /api/auth/logout` — revokes the current access token in MySQL; the UI then discards it.

Signup and login return a user object, `accessToken`, `tokenType`, and `expiresIn`. Passwords are stored as BCrypt hashes and never returned by the API. Duplicate email addresses return `409`; invalid credentials return `401`; invalid request fields return `400`.

## Applications API

Every route below requires the bearer token returned by login or signup. Application records are scoped to the authenticated user.

- `GET /api/applications` — list the user's applications, newest first
- `POST /api/applications` — create `{ "company": "Figma", "role": "Product Designer", "jobType": "Full-time", "location": "Remote", "sourceUrl": "https://example.com/role", "status": "Applied", "matchScore": 92, "notes": "Follow up next week" }`
- `GET /api/applications/{id}` — view one application owned by the signed-in user
- `PUT /api/applications/{id}` — update company, role, job type, location, URL, status, match score, and notes
- `PATCH /api/applications/{id}/status` — update with `{ "status": "Interview" }`
- `DELETE /api/applications/{id}` — delete an application owned by the signed-in user

Allowed statuses are `Saved`, `Applied`, `Interview`, `Offer`, and `Rejected`.

## Resume uploads

Resume uploads are private to the signed-in user. The API accepts PDF and DOCX files up to 10 MB and stores them under `job-application-tracker/src/main/resources/resumes/{userId}` by default. Set `RESUME_STORAGE_DIR` to choose a different writable directory. Each successful upload creates a new version; previous versions stay available in the history.

- `GET /api/resumes` — list the user's resume versions, newest first
- `POST /api/resumes` — multipart form upload using the `file` field
- `GET /api/resumes/{id}/file` — retrieve a version (PDF inline; DOCX source file)
- `GET /api/resumes/{id}/preview` — retrieve extracted text for DOCX preview (PDF returns an empty body)

The UI previews PDF files in an embedded viewer and DOCX files as extracted document text. Resume metadata is stored in MySQL; file bytes remain in the configured storage directory.

## Backend package layout

Backend code is grouped by feature, with controllers, DTOs, entities, and repositories kept in separate packages:

- `auth/controller`, `auth/dto`, `auth/entity`, `auth/repository`, `auth/service`
- `application/controller`, `application/dto`, `application/entity`, `application/repository`
- `resume/controller`, `resume/dto`, `resume/entity`, `resume/repository`
- `common/security` and `common/exception` for shared infrastructure


## Frontend package layout

The React UI is organized under `ui/src` by app shell, feature, and shared concerns:

- `app` contains the application shell and page coordination
- `features` contains welcome, overview, applications, discovery, resume, ATS, insights, and settings screens
- `shared/components`, `shared/data`, and `shared/utils` hold reusable UI, sample data, and display mapping
- `styles` contains the global stylesheet; `main.jsx` is the Vite entry point

## ATS match API

ATS reports use a resume version already uploaded by the signed-in user. Resume text is extracted from PDF or DOCX files and compared with supplied job text or text fetched from a public HTTP/HTTPS job page. The URL fetch rejects local/private network addresses and does not follow redirects; pages that block server access should be pasted into the description field. Reports are rules-based keyword comparisons, saved to MySQL for the current user.

- `POST /api/ats/reports` — create a report using `{ "resumeVersionId": 1, "jobTitle": "Product Designer", "jobUrl": "https://example.com/role" }` or provide `jobDescription` instead of `jobUrl`
- `GET /api/ats/reports` — list the signed-in user's reports, newest first
- `GET /api/ats/reports/{id}` — retrieve one of the signed-in user's reports

Each report includes the overall match score, keyword coverage, matched and missing keywords, strengths, recommendations, resume version, and creation time.
