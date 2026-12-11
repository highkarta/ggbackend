# Gear & Ghats — Backend

![Java 17](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Javalin 6.7.0](https://img.shields.io/badge/Javalin-6.7.0-4A90D9)
![MySQL](https://img.shields.io/badge/MySQL-JDBC-4479A1?logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-build-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-container-2496ED?logo=docker&logoColor=white)
![Render](https://img.shields.io/badge/Hosted%20on-Render-46E3B7)

**Gear & Ghats** is a motorcycle touring and rider-community platform. Riders discover curated routes, share ride experiences and rate routes; creators contribute new routes; administrators review those contributions and publish routes.

This repository is the **backend**: a Java 17 REST API built with [Javalin](https://javalin.io/) that persists data in MySQL through plain JDBC. It serves the React frontend ([gear-and-ghats-source](https://github.com/highkarta/gear-and-ghats-source)) and covers:

- **Riders** — browse published routes with waypoints, post experiences (with optional photo and rating), like, comment and bookmark.
- **Creators** — submit routes (details, waypoints, cover image), track review status, read admin feedback and resubmit rejected routes.
- **Administrators** — view dashboard statistics, review submissions, approve or reject them with feedback, and publish routes directly.

The frontend sends JSON and multipart requests to the `/api/*` endpoints; the backend reads and writes MySQL and stores uploaded images on local disk, served under `/uploads/*`.

## Table of Contents

1. [Live Deployment](#live-deployment)
2. [Key Features](#key-features)
3. [Technology Stack](#technology-stack)
4. [System Architecture](#system-architecture)
5. [Backend Project Structure](#backend-project-structure)
6. [API Module Responsibilities](#api-module-responsibilities)
7. [Database Design](#database-design)
8. [User Roles and Permissions](#user-roles-and-permissions)
9. [API Endpoint Documentation](#api-endpoint-documentation)
10. [Creator-to-Admin Route Approval Workflow](#creator-to-admin-route-approval-workflow)
11. [Local Installation and Setup](#local-installation-and-setup)
12. [Environment Variables](#environment-variables)
13. [Docker Setup](#docker-setup)
14. [Cloud Deployment](#cloud-deployment)
15. [Authentication and Security](#authentication-and-security)
16. [Error Handling and Data Integrity](#error-handling-and-data-integrity)
17. [Testing and API Verification](#testing-and-api-verification)
18. [Known Limitations and Future Improvements](#known-limitations-and-future-improvements)
19. [Contributing](#contributing)
20. [License and Acknowledgments](#license-and-acknowledgments)

---

## Live Deployment

| Item | Value |
|------|-------|
| Live frontend | <https://gear-and-ghats.vercel.app> |
| Live backend (API base URL) | <https://gear-ghats-backend.onrender.com> |
| Frontend repository | <https://github.com/highkarta/gear-and-ghats-source> |
| Backend repository | <https://github.com/highkarta/ggbackend> |
| Backend hosting | Render (Docker) |
| Database hosting | Aiven (MySQL) |
| Frontend hosting | Vercel |

Quick availability check:

```bash
curl https://gear-ghats-backend.onrender.com/api/health
```

Expected response:

```json
{"status":"success","message":"Gear & Ghats API is running!"}
```

> The base URL itself is **not** an endpoint: no handler is registered for `/`, so opening it in a browser returns a not-found response. All API routes live under `/api/`, and uploaded images under `/uploads/`.
>
> This README documents what the source code implements. It does not claim that every feature has been verified in the live deployment.

---

## Key Features

### Authentication and User Management

- Registration (`RIDER` or `CREATOR` only) and login with email and password.
- Server-side sessions: an opaque random token held in an in-memory map (24-hour lifetime), delivered to the browser in an `HttpOnly` cookie named `gg_session`.
- Session restore (`/api/auth/me`) and logout (server-side invalidation).
- Role-based access control (`RIDER`, `CREATOR`, `ADMIN`) enforced for creator and admin endpoints.
- Public profile read and profile update (name, location, bio, profile and banner images). See [Known Limitations](#known-limitations-and-future-improvements): profile update is not authenticated.
- Administrator accounts cannot be created through the API; the only seed source in the repo is the optional demo data script.

### Route Discovery

- List all published routes and fetch a single route with its waypoints.
- Per route: difficulty (`Easy`, `Intermediate`, `Advanced`, `Expert`), terrain, distance (km), elevation gain (m), estimated time, best season, cover image, rider count and rating value.
- Waypoints include name, type, description, latitude and longitude.
- The stored `rating` and `riders_count` columns are returned as saved. They are **not** recalculated from community posts.

### Community System

- Create and list community posts (JSON or multipart with an optional JPEG/PNG photo).
- Posts may be linked to a route and carry an optional 1–5 rating (rating requires a route).
- Like / unlike, comment / delete own comment, bookmark / remove bookmark, list saved posts.
- Top posts (route-linked posts ranked by likes, then comments) and posts for a single route.

### Reviews and Ratings

- `GET /api/routes/{routeId}/reviews` builds a review summary from route-linked community posts:
  - `total_experiences`: all posts for the route by active users.
  - `total_ratings` and `average_rating`: posts with a rating of 1–5.
  - `reviews`: the **top 3** rated posts, ordered by like count, then rating, then newest.
- Reviews are community posts; there is no separate review table.

### Creator System

- Submit a route as `multipart/form-data`: JSON `payload` (details and 2–25 waypoints) plus a `cover_image`.
- Submissions are stored as `pending` together with their waypoints in one transaction.
- List own submissions, view one submission, and see status and administrator feedback.
- Only `rejected` submissions can be edited; saving an edit returns the submission to `pending` and clears the feedback and review fields.

### Admin System

- Dashboard statistics: published routes, total / pending / approved / rejected submissions.
- List submissions, filtered by `status` (`all`, `pending`, `approved`, `rejected`); a dedicated pending queue; submission detail with creator information.
- Approve a pending submission (publishes it as a route) or reject it with required feedback.
- Publish a route directly, without a creator submission.
- Not implemented: editing or deleting published routes, user management.

---

## Technology Stack

### Backend

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 17 (`maven.compiler.release`) | Language and runtime |
| Javalin | 6.7.0 | HTTP server, routing, CORS, static file hosting |
| Jackson Databind | 2.19.2 | JSON (de)serialization |
| SLF4J Simple | 2.0.17 | Logging backend for Javalin |
| MySQL Connector/J | 8.4.0 | JDBC driver for MySQL |
| JDBC | (JDK API) | Direct database access with `PreparedStatement` |
| Apache Maven | 3.9 (version used in the Dockerfile build image) | Build and dependency management |
| maven-compiler-plugin | 3.14.0 | Compilation |
| exec-maven-plugin | 3.5.0 | `mvn exec:java` entry point |
| `javax.imageio` | (JDK API) | Image validation and re-encoding |
| MySQL server | Not pinned in the repository | Relational database |

### Deployment infrastructure

| Technology | Purpose |
|------------|---------|
| Docker (`maven:3.9-eclipse-temurin-17`, `eclipse-temurin:17-jre`) | Multi-stage container image |
| Render | Backend hosting |
| Aiven | Managed MySQL |

### Frontend (separate repository)

React, Vite and Tailwind CSS, hosted on Vercel.

---

## System Architecture

The backend is a **single Javalin application**. `ApiServer` creates the server and delegates to route modules, each of which registers its own endpoints and queries MySQL through JDBC. This is a modular, handler-centric design; it is not microservices, and there is no separate service layer behind the API modules.

```mermaid
flowchart LR
    Browser["Browser"] --> FE["React frontend<br/>(Vercel)"]
    FE -->|"HTTPS: JSON, multipart,<br/>gg_session cookie"| API

    subgraph Render["Render: Docker container"]
        API["Javalin server<br/>ApiServer"]
        API --> M["Route modules<br/>System, Profile, Auth, Route,<br/>Community, Review, Creator"]
        M --> U["util: AuthUtil, PasswordUtil,<br/>ServerConfig, DBConnection"]
        M --> FS[("uploads/community<br/>uploads/routes<br/>local disk")]
        API -. "static files<br/>/uploads/*" .-> FS
    end

    U -->|"JDBC<br/>(connection per request)"| DB[("MySQL<br/>Aiven")]
```

Key points drawn from the code:

- **Sessions** live in a `ConcurrentHashMap` inside `AuthUtil`, in the memory of the single JVM.
- **Database access** opens a new JDBC connection per operation through `DBConnection.getConnection()`; there is no connection pool.
- **Uploads** are re-encoded and written to `uploads/community` and `uploads/routes` relative to the working directory, and served by Javalin static file hosting.
- **CORS** allows one configured origin (`FRONTEND_ORIGIN`) with credentials.

---

## Backend Project Structure

```text
ggbackend/
├── pom.xml                  # Maven build (sources are compiled from the parent directory, see note)
├── Dockerfile               # Multi-stage image (Maven build -> JRE runtime)
├── .dockerignore
├── .gitignore
├── api/                     # REST route modules
│   ├── ApiServer.java       # Entry point: server, CORS, static files, module registration
│   ├── AuthRoutes.java      # Signup, login, session restore, logout
│   ├── ProfileRoutes.java   # User profile read/update
│   ├── RouteRoutes.java     # Published route list and details
│   ├── CommunityRoutes.java # Posts, likes, comments, bookmarks, photo upload
│   ├── ReviewRoutes.java    # Route review summary and top reviews
│   ├── CreatorRoutes.java   # Creator submissions + admin review/publishing
│   └── SystemRoutes.java    # Health check and database test
├── util/
│   ├── ServerConfig.java    # Port, frontend origin, backend base URL, image URLs
│   ├── DBConnection.java    # JDBC connection (env vars or local properties file)
│   ├── AuthUtil.java        # In-memory session tokens
│   └── PasswordUtil.java    # Password transformation (not a secure hash)
├── model/                   # Plain Java model classes (Route, User, Rider, Creator, Admin, ...)
├── dao/                     # DAO interfaces and JDBC implementations (Route, Rider, CustomBike)
│   └── impl/
├── enums/                   # ApplicationStatus, Difficulty, UserRole
└── resources/
    ├── schema.sql           # Database schema
    ├── seed.sql             # 12 routes and 36 waypoints
    ├── demo_data.sql        # Optional development data
    ├── db.properties.example
    └── class-diagram.png
```

Notes:

- **Build layout.** `pom.xml` sets `<sourceDirectory>` to the parent directory and includes `ggbackend/**/*.java`. The repository folder must therefore be named **`ggbackend`** (the default when cloning), and Maven must be run from inside it.
- **Legacy code.** The `model`, `dao` and `enums` packages are not referenced by the API modules in `api/`; the REST handlers query the database directly. They are kept in the repository but are not part of the request path.
- **Runtime directories.** `uploads/` is created at startup and is git-ignored. Empty `exception/`, `service/` and `lib/` folders may exist locally but contain no tracked files.

---

## API Module Responsibilities

`ApiServer.main` builds the Javalin instance (6 MB request-size limit, CORS for `FRONTEND_ORIGIN` with credentials, static hosting for `/uploads/community` and `/uploads/routes`), then registers the modules in this order and starts listening on `0.0.0.0:${PORT}`.

| Module | Responsibility |
|--------|----------------|
| `SystemRoutes` | `/api/health` liveness check and `/api/db-test` database connectivity check. |
| `ProfileRoutes` | Read and update user profiles. |
| `AuthRoutes` | Registration (with role-specific profile row in one transaction), login (cookie session), session restore, logout. |
| `RouteRoutes` | Public list of published routes and single-route detail with waypoints. |
| `CommunityRoutes` | Community posts (JSON or multipart with photo), top and per-route posts, likes, comments, bookmarks. |
| `ReviewRoutes` | Rating summary and top reviews for a route, derived from community posts. |
| `CreatorRoutes` | Creator route submissions (create, list, view, edit-after-rejection) **and** all admin endpoints (stats, submission review, approve, reject, direct publish). |

---

## Database Design

Schema file: [`resources/schema.sql`](resources/schema.sql). Database name: **`gear_and_ghats`** (created by the script with `CREATE DATABASE IF NOT EXISTS`). Tables use `CREATE TABLE IF NOT EXISTS`.

| Table | Purpose |
|-------|---------|
| `users` | All accounts: name, unique email, `password_hash`, `role` (`RIDER`/`CREATOR`/`ADMIN`), `is_active`, level, XP, profile fields. |
| `riders` | Rider profile row per rider user (`license_no`, unique). |
| `creators` | Creator profile row per creator user (`expertise`, `years_experience`, `creator_status`, default `APPLIED`). |
| `admins` | Admin profile row per admin user. |
| `bikes` | Bike catalogue table. Not used by any REST endpoint (only by the legacy DAO). |
| `routes` | Published routes (`route_id` string primary key such as `route-12`), including `published_by_admin`. |
| `route_waypoints` | Waypoints of published routes. |
| `community_posts` | Posts; optionally linked to a route; optional 1–5 `rating` and image URL. |
| `post_likes` | Likes; composite primary key `(post_id, user_id)`. |
| `post_comments` | Comments on posts. |
| `post_bookmarks` | Saved posts; composite primary key `(post_id, user_id)`. |
| `route_submissions` | Creator submissions with `approval_status` (`pending`/`approved`/`rejected`), `admin_feedback`, reviewer and `published_route_id`. |
| `route_submission_waypoints` | Ordered (`sort_order`) waypoints of a submission. |

Relationships, as defined by the foreign keys:

- `riders`, `creators`, `admins` → `users` (`ON DELETE CASCADE`). The schema does not put a `UNIQUE` constraint on `user_id` in these tables, so "one profile per user" is maintained by application logic (signup), not by the database.
- `route_waypoints` → `routes` (`ON DELETE CASCADE`).
- `community_posts` → `users` (no cascade rule) and → `routes` (`ON DELETE SET NULL`).
- `post_likes`, `post_comments`, `post_bookmarks` → `community_posts` and `users` (`ON DELETE CASCADE`).
- `route_submissions.creator_user_id` and `reviewed_by` → `users`; `published_route_id` → `routes` (`ON DELETE SET NULL`, and `UNIQUE`, so one route cannot be linked to two submissions).
- `route_submission_waypoints` → `route_submissions` (`ON DELETE CASCADE`).
- `routes.published_by_admin` → `users` (`ON DELETE SET NULL`).

```mermaid
erDiagram
    users ||--o{ riders : "has"
    users ||--o{ creators : "has"
    users ||--o{ admins : "has"
    users ||--o{ community_posts : "writes"
    users ||--o{ post_likes : "likes"
    users ||--o{ post_comments : "writes"
    users ||--o{ post_bookmarks : "saves"
    users ||--o{ route_submissions : "creates"
    users |o--o{ route_submissions : "reviews"
    users |o--o{ routes : "publishes"
    routes ||--o{ route_waypoints : "has"
    routes |o--o{ community_posts : "referenced by"
    routes |o--o| route_submissions : "published from"
    community_posts ||--o{ post_likes : "receives"
    community_posts ||--o{ post_comments : "receives"
    community_posts ||--o{ post_bookmarks : "saved as"
    route_submissions ||--o{ route_submission_waypoints : "has"

    users {
        int user_id PK
        string email UK
        string password_hash
        enum role
        boolean is_active
    }
    routes {
        string route_id PK
        string title
        enum difficulty
        int published_by_admin FK
    }
    route_waypoints {
        int waypoint_id PK
        string route_id FK
        double latitude
        double longitude
    }
    community_posts {
        int post_id PK
        int user_id FK
        string route_id FK
        tinyint rating
    }
    post_likes {
        int post_id PK
        int user_id PK
    }
    post_bookmarks {
        int post_id PK
        int user_id PK
    }
    post_comments {
        int comment_id PK
        int post_id FK
        int user_id FK
    }
    route_submissions {
        int submission_id PK
        int creator_user_id FK
        int reviewed_by FK
        string published_route_id FK
        enum approval_status
    }
    route_submission_waypoints {
        int id PK
        int submission_id FK
        int sort_order
    }
```

`riders`, `creators`, `admins` and `bikes` are omitted from the attribute blocks for brevity; see the schema file.

---

## User Roles and Permissions

Authentication is a valid `gg_session` cookie. "Role enforced" means the handler loads the user's `role` and `is_active` from the database and rejects mismatches (`requireRole` in `CreatorRoutes`). Mutating community and creator/admin endpoints also require the request `Origin` header to equal `FRONTEND_ORIGIN`.

| Capability | Guest | Rider | Creator | Admin | Enforced by backend? |
|------------|:-----:|:-----:|:-------:|:-----:|----------------------|
| Health check, route list/detail, route reviews | Yes | Yes | Yes | Yes | Public |
| View community posts, comments, top posts, route posts | Yes | Yes | Yes | Yes | Public (user-specific flags such as `is_liked` need a session) |
| View a user profile | Yes | Yes | Yes | Yes | Public (response includes the email) |
| Update a user profile | Yes* | Yes | Yes | Yes | **No authentication or ownership check** (see limitations) |
| Create posts, like, comment, bookmark | No | Yes | Yes | Yes | Session + Origin; any active role |
| Delete a comment | No | Own | Own | Own | Session + ownership in SQL |
| Submit / list / view / edit own route submissions | No | No | Yes | No | `CREATOR` role |
| Dashboard stats, review submissions, approve, reject, publish directly | No | No | No | Yes | `ADMIN` role |

\* Anyone who can reach the API.

Additional notes:

- Sign-up lets a user choose `RIDER` or `CREATOR`. A new creator receives `creator_status = 'APPLIED'` in `creators`, but the submission endpoints check only `users.role`, so **a newly registered creator can submit immediately**; `creator_status` is not consulted.
- `ADMIN` accounts cannot be registered through the API.
- Deactivated users (`is_active = FALSE`) cannot log in, and the creator/admin and community write paths check `is_active`.

---

## API Endpoint Documentation

34 endpoints are registered. **Auth** column legend:

- **Public** — no session required.
- **Session** — valid `gg_session` cookie required.
- **Session (optional)** — works without a session; with one, per-user flags are filled in.
- **Role: X** — session and database role `X` required.
- **Origin** — the request `Origin` header must equal `FRONTEND_ORIGIN`, otherwise `403 Request origin not allowed.` Browsers send this header automatically; with `curl` you must add it.

All responses are JSON of the form `{"status":"success"|"error", ...}` (error responses carry `message`).

### System and Health

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/health` | Public | Liveness check. |
| GET | `/api/db-test` | Public | Opens a JDBC connection and returns the database name; `500` on failure. |

### Authentication

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| POST | `/api/auth/signup` | Public | Register a `RIDER` or `CREATOR`. Returns `201` with `user` and a `token` field in the body (no cookie is set). `409` if the email exists. |
| POST | `/api/auth/login` | Public | Verifies credentials, sets the `gg_session` cookie, returns `user`. `401` for bad credentials or inactive accounts. |
| GET | `/api/auth/me` | Session | Returns the current user, or `401`. |
| POST | `/api/auth/logout` | Public (uses cookie if present) | Invalidates the server-side session and clears the cookie. |

### User Profiles

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/users/{userId}/profile` | Public | Profile of any user (includes `email`, `role`, level, XP). |
| PUT | `/api/users/{userId}/profile` | **None enforced** | Updates `name` (2–100 chars), `location` (≤100), `bio` (≤300), `profile_image`, `banner_image`. |

### Routes

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/routes` | Public | All published routes ordered by title (`count`, `routes`). |
| GET | `/api/routes/{routeId}` | Public | One route plus its `waypoints` (ordered by `waypoint_id`); `404` if unknown. |

### Community Posts

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/community/posts` | Session (optional) | All posts, newest first, with `likes_count`, `comments_count`, `is_liked`, `is_bookmarked`. |
| POST | `/api/community/posts` | Session + Origin | Create a post. JSON or multipart (see below). Returns `201` and `post_id`. |
| GET | `/api/community/posts/top` | Public | Top 3 route-linked posts (likes, then comments, then rating, then newest). |
| GET | `/api/community/routes/{routeId}/posts` | Public | Posts for one route, newest first. |

### Likes

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| POST | `/api/community/posts/{postId}/like` | Session + Origin | Like a post (idempotent). Returns `is_liked` and `likes_count`. |
| DELETE | `/api/community/posts/{postId}/like` | Session + Origin | Remove the like. Returns `is_liked` and `likes_count`. |

### Comments

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/community/posts/{postId}/comments` | Session (optional) | Comments for a post; `is_owner` marks the caller's own. |
| POST | `/api/community/posts/{postId}/comments` | Session + Origin | Body `{"comment_text": "..."}` (1–1000 chars). Returns `201`, the `comment` and `comments_count`. |
| DELETE | `/api/community/posts/{postId}/comments/{commentId}` | Session + Origin | Deletes the caller's own comment; `404` if missing or not owned. |

### Bookmarks

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| POST | `/api/community/posts/{postId}/bookmark` | Session + Origin | Save a post (idempotent). |
| DELETE | `/api/community/posts/{postId}/bookmark` | Session + Origin | Remove a saved post. |
| GET | `/api/community/bookmarks` | Session | The caller's saved posts, most recently saved first. |

### Reviews

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/routes/{routeId}/reviews` | Session (optional) | `summary` (`total_experiences`, `total_ratings`, `average_rating`) and up to 3 top `reviews`. `404` for unknown routes. |

### Creator Submissions

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/creator/routes` | Role: CREATOR | The caller's submissions, newest first. |
| GET | `/api/creator/routes/{submissionId}` | Role: CREATOR | One of the caller's submissions (`404` otherwise). |
| POST | `/api/creator/routes` | Role: CREATOR + Origin | Submit a route (multipart). Returns `201` with the `submission` (`pending`). |
| PUT | `/api/creator/routes/{submissionId}` | Role: CREATOR + Origin | Edit and resubmit. Only `rejected` submissions (`409` otherwise). Multipart; `cover_image` optional if `image_url` in the payload matches the stored one. |

### Admin Operations

| Method | Endpoint | Authentication | Description |
|--------|----------|----------------|-------------|
| GET | `/api/admin/stats` | Role: ADMIN | `published_routes`, `total_submissions`, `pending`, `approved`, `rejected`. |
| GET | `/api/admin/submissions?status=` | Role: ADMIN | List submissions; `status` is `all` (default), `pending`, `approved` or `rejected` (`400` otherwise). |
| GET | `/api/admin/routes/pending` | Role: ADMIN | Pending submissions, oldest first. |
| GET | `/api/admin/routes/{submissionId}` | Role: ADMIN | Submission detail (admin view). |
| POST | `/api/admin/routes` | Role: ADMIN + Origin | Publish a route directly (multipart, same payload as a submission). Returns `201`. |
| POST | `/api/admin/routes/{submissionId}/approve` | Role: ADMIN + Origin | Approve a pending submission and publish it. `409` if not pending. |
| POST | `/api/admin/routes/{submissionId}/reject` | Role: ADMIN + Origin | Body `{"feedback": "..."}` (required, ≤1000 chars; `admin_feedback` is also accepted). `409` if not pending. |

### Request Details

**Creator / admin multipart payload** (`POST /api/creator/routes`, `PUT /api/creator/routes/{id}`, `POST /api/admin/routes`):

| Part | Content |
|------|---------|
| `payload` | JSON text (form field, or a JSON file part up to 200 KB). |
| `cover_image` | JPEG or PNG, ≤ 5 MB, ≤ 8000 × 8000 px (≤ 25 MP). Required for create and direct publish. |

Payload validation: `title` 3–100 chars; `description` 20–2000; `difficulty` ∈ {`Easy`, `Intermediate`, `Advanced`, `Expert`}; `terrain` ∈ {`Mountain`, `Gravel`, `Off-Road`, `Paved`, `Coastal`}; `distance_km` in (0, 20000]; `elevation_gain_m` in [0, 20000]; `est_time` 1–50; optional `best_season` (≤50); 2–25 `waypoints`, each with `name`, `latitude` (−90..90), `longitude` (−180..180), optional `description` (≤500), `type` ∈ {`Stop`, `Viewpoint`, `Mountain Pass`, `Cafe / Food Break`, `Scenic Photo Spot`} (defaults to `Stop`) and optional `time` (stored as `visit_time`).

**Create post** (`POST /api/community/posts`): JSON `{title?, content, route_id?, rating?}` or multipart with the same field names plus an optional single `photo` file (JPEG/PNG, ≤ 5 MB). `content` is required (≤ 5000), `title` ≤ 200, `rating` is an integer 1–5 and requires `route_id`; the route must exist.

### Examples

**Health check**

```bash
curl http://localhost:7070/api/health
```

```json
{"status":"success","message":"Gear & Ghats API is running!"}
```

**Register**

```bash
curl -X POST http://localhost:7070/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Rider","email":"rider@example.com","password":"ChangeMe123","role":"RIDER"}'
```

```json
{
  "status": "success",
  "message": "Account created successfully!",
  "token": "<opaque session token>",
  "user": { "user_id": 1, "name": "Test Rider", "email": "rider@example.com", "role": "RIDER", "level": 0, "exp_points": 0, "location": null }
}
```

**Login** (stores the session cookie in a local cookie jar)

```bash
curl -c cookies.txt -X POST http://localhost:7070/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"rider@example.com","password":"ChangeMe123"}'
```

```json
{
  "status": "success",
  "message": "Login successful!",
  "user": { "user_id": 1, "name": "Test Rider", "email": "rider@example.com", "role": "RIDER" }
}
```

(The real response also includes `level`, `exp_points`, `location`, `bio`, `profile_image` and `banner_image`. The session token is delivered only in the `Set-Cookie` header.)

**Fetch routes**

```bash
curl http://localhost:7070/api/routes
```

```json
{
  "status": "success",
  "count": 12,
  "routes": [
    { "route_id": "route-1", "title": "Ladakh Circuit", "difficulty": "Advanced", "terrain": "Mountain",
      "distance_km": 720.0, "elevation_gain_m": 3500.0, "est_time": "18-20 hrs", "best_season": "May – Oct",
      "riders_count": 7989, "rating": 4.8, "image_url": "https://…" }
  ]
}
```

(`count` is 12 on a database loaded with `seed.sql` only.)

**Create a community post**

```bash
curl -b cookies.txt -X POST http://localhost:7070/api/community/posts \
  -H "Origin: http://localhost:5173" \
  -H "Content-Type: application/json" \
  -d '{"title":"Great ride","content":"Smooth roads and amazing views.","route_id":"route-1","rating":5}'
```

```json
{"status":"success","message":"Post created successfully!","post_id":1}
```

**Submit a creator route** (logged in as a `CREATOR`)

```bash
curl -b creator-cookies.txt -X POST http://localhost:7070/api/creator/routes \
  -H "Origin: http://localhost:5173" \
  -F 'payload={"title":"Sample Loop","description":"A scenic loop for weekend rides.","difficulty":"Easy","terrain":"Paved","distance_km":120,"elevation_gain_m":300,"est_time":"4 hrs","best_season":"Oct – Mar","waypoints":[{"name":"Start","latitude":12.97,"longitude":77.59,"type":"Stop"},{"name":"Viewpoint","latitude":13.05,"longitude":77.65,"type":"Viewpoint"}]};type=application/json' \
  -F "cover_image=@cover.jpg"
```

Response: `201` with `{"status":"success","submission":{...,"approval_status":"pending"}}`.

**Admin approve / reject**

```bash
curl -b admin-cookies.txt -X POST http://localhost:7070/api/admin/routes/1/approve \
  -H "Origin: http://localhost:5173"
```

```json
{"status":"success","message":"Route approved and published.","published_route_id":"route-13","submission":{ "...": "..." }}
```

```bash
curl -b admin-cookies.txt -X POST http://localhost:7070/api/admin/routes/1/reject \
  -H "Origin: http://localhost:5173" -H "Content-Type: application/json" \
  -d '{"feedback":"Please add more waypoint detail."}'
```

```json
{"status":"success","message":"Route rejected.","submission":{ "...": "..." }}
```

---

## Creator-to-Admin Route Approval Workflow

1. **Submit.** A creator `POST`s `/api/creator/routes` (multipart). The cover image is validated, re-encoded and saved; then one transaction inserts the `route_submissions` row (`approval_status = 'pending'`) and all `route_submission_waypoints`. If the insert fails, the transaction is rolled back and the saved image is deleted.
2. **Review.** An admin lists `/api/admin/submissions?status=pending` (or `/api/admin/routes/pending`) and opens `/api/admin/routes/{id}`.
3. **Approve.** `POST /api/admin/routes/{id}/approve`, within one transaction: locks the submission row (`SELECT … FOR UPDATE`), requires `pending`, derives the next ID (`route-<max+1>`), copies the submission into `routes` and its waypoints into `route_waypoints` (in `sort_order`), then marks the submission `approved` with `published_route_id`, `reviewed_by`, `reviewed_at`. Any failure rolls the whole transaction back. A JVM-level lock serializes ID generation within one server instance.
4. **Reject.** `POST /api/admin/routes/{id}/reject` with feedback performs a single conditional `UPDATE … WHERE approval_status = 'pending'`, so it cannot overwrite a concurrent approval.
5. **Feedback and resubmission.** The creator sees `admin_feedback` on the rejected submission. `PUT /api/creator/routes/{id}` (rejected only) replaces the details and waypoints, clears feedback and review fields, and sets the status back to `pending`.
6. **Discovery.** Approved routes are ordinary rows in `routes`, immediately returned by `GET /api/routes` and `GET /api/routes/{routeId}`.

**Direct publishing.** `POST /api/admin/routes` lets an admin publish a route without a submission. It uses the same payload and ID generation, and inserts the route and waypoints in one transaction (`published_by_admin` is the admin).

```mermaid
flowchart TD
    A["Creator: POST /api/creator/routes"] --> B["Validate payload and image"]
    B --> C["Transaction: insert submission + waypoints<br/>status = pending"]
    C --> D{"Admin review"}
    D -->|"POST .../approve"| E["Transaction: lock row, generate route-N,<br/>copy to routes + route_waypoints,<br/>status = approved"]
    D -->|"POST .../reject + feedback"| F["status = rejected<br/>admin_feedback saved"]
    E --> G["Visible in GET /api/routes"]
    F --> H["Creator: PUT /api/creator/routes/id<br/>status back to pending"]
    H --> D
    I["Admin: POST /api/admin/routes<br/>direct publish"] --> J["Transaction: insert route + waypoints"]
    J --> G
```

---

## Local Installation and Setup

### Prerequisites

| Requirement | Notes |
|-------------|-------|
| JDK 17 or newer | The project targets release 17. |
| Apache Maven | 3.9 is used in the Docker build. |
| MySQL server | Version is not pinned; a recent MySQL 8.x is expected. |
| Git | To clone the repository. |
| Docker | Optional. |

### Clone

Keep the default folder name `ggbackend` (required by the build layout, see [Backend Project Structure](#backend-project-structure)).

```bash
git clone https://github.com/highkarta/ggbackend.git
cd ggbackend
```

### Database setup

Run the scripts from the repository root, in this order:

```bash
mysql -u <db_user> -p < resources/schema.sql
mysql -u <db_user> -p < resources/seed.sql
mysql -u <db_user> -p < resources/demo_data.sql   # optional, development only
```

| Script | Content | Safe to re-run? |
|--------|---------|-----------------|
| `schema.sql` | Creates database `gear_and_ghats` and all tables (`IF NOT EXISTS`). | Yes. It does not drop or migrate existing tables. |
| `seed.sql` | 12 published routes and 36 waypoints. | **No.** Run once on a fresh database; route IDs are fixed, so a second run fails on duplicate keys. |
| `demo_data.sql` | Demo users (riders, creators, admins), sample posts and submissions. Contains shared development credentials. | **No.** Run once, **never in production**. |

The only way to obtain an admin account locally is to load `demo_data.sql` (or insert `users` and `admins` rows manually).

### Database configuration

Create `resources/db.properties` (git-ignored) from the example:

```properties
db.url=jdbc:mysql://localhost:3306/gear_and_ghats
db.user=your_db_user
db.password=your_db_password
```

Property names are `db.url`, `db.user`, `db.password`. The file path is resolved relative to the working directory, so run the server from the repository root.

> `resources/db.properties.example` points to a database named `GearAndGhats`, while `schema.sql` creates `gear_and_ghats`. On case-sensitive systems these are different names, so use `gear_and_ghats` as shown above.

If any of `DB_URL`, `DB_USER`, `DB_PASSWORD` is set, environment variables are used instead (see [Environment Variables](#environment-variables)).

### Build and run

```bash
mvn compile
mvn exec:java
```

The server listens on port **7070** by default, so the local API base URL is `http://localhost:7070`. The default allowed frontend origin is `http://localhost:5173` (Vite's default dev port).

Verify startup:

```bash
curl http://localhost:7070/api/health
curl http://localhost:7070/api/db-test
```

---

## Environment Variables

| Variable | Description | Required | Default or example |
|----------|-------------|----------|--------------------|
| `PORT` | HTTP port (integer 1–65535, otherwise startup fails). | No | `7070` |
| `DB_URL` | JDBC URL. | Required for env-based DB config | `jdbc:mysql://<host>:<port>/<database>` |
| `DB_USER` | Database user. | Required with `DB_URL` | `<db_user>` |
| `DB_PASSWORD` | Database password. | Required with `DB_URL` | `<db_password>` |
| `FRONTEND_ORIGIN` | The single allowed browser origin: CORS and the `Origin` check on write endpoints. | No (but required for a deployed frontend) | `http://localhost:5173`; e.g. `https://<your-frontend-domain>` |
| `BACKEND_BASE_URL` | Public base URL of this API, used to build uploaded-image URLs (`<base>/uploads/community/…`, `<base>/uploads/routes/…`). Trailing slashes are removed. | No (but required when deployed) | `http://localhost:<PORT>` |

**Precedence.** `DBConnection` checks the environment first: if **any** of `DB_URL`, `DB_USER`, `DB_PASSWORD` is set, **all three** must be non-blank or the connection fails with an explicit error, and `resources/db.properties` is ignored. Only when none is set does it read `resources/db.properties`. The other variables have no file-based equivalent.

Never commit real values. `resources/db.properties` and `.env*` files are git-ignored.

---

## Docker Setup

The [`Dockerfile`](Dockerfile) is a multi-stage build:

| Stage | Base image | What it does |
|-------|-----------|--------------|
| `build` | `maven:3.9-eclipse-temurin-17` | Copies `pom.xml`, pre-fetches dependencies, copies the source, runs `mvn clean package -DskipTests`, then copies runtime dependencies to `target/dependency`. |
| runtime | `eclipse-temurin:17-jre` | Copies `target/classes` to `classes/` and dependency JARs to `lib/`, creates `uploads/community` and `uploads/routes`, sets `ENV PORT=7070`, `EXPOSE 7070`, and starts `java -cp classes:lib/* ggbackend.api.ApiServer`. |

`.dockerignore` excludes `.git`, IDE files, build output (`target`, `bin`, `classes`), `resources/db.properties`, `.env*` and `uploads`, so no credentials or local uploads enter the image. Because `db.properties` is excluded, the container must be configured with environment variables.

Build and run (placeholders; use an untracked env file to keep credentials out of shell history):

```bash
docker build -t ggbackend .
```

```bash
docker run --rm -p 7070:7070 --env-file ./backend.env ggbackend
```

where `backend.env` (not committed) contains:

```text
DB_URL=jdbc:mysql://<db-host>:3306/gear_and_ghats
DB_USER=<db_user>
DB_PASSWORD=<db_password>
FRONTEND_ORIGIN=http://localhost:5173
BACKEND_BASE_URL=http://localhost:7070
```

Notes:

- From inside a container, `localhost` is the container itself. For a MySQL server on the host machine use a host address such as `host.docker.internal` (Docker Desktop).
- Uploaded files are written inside the container's filesystem (`/app/ggbackend/uploads/...`) and are lost when the container is removed. Mount a volume at `/app/ggbackend/uploads` to keep them locally.

---

## Cloud Deployment

| Component | Platform | Notes |
|-----------|----------|-------|
| Frontend | Vercel | Calls the Render API base URL. |
| Backend | Render | Built from this repository's `Dockerfile` (the repository history includes a Render deployment configuration commit). |
| Database | Aiven | Managed MySQL, reached over JDBC. |

Backend configuration on Render uses environment variables:

- `DB_URL`, `DB_USER`, `DB_PASSWORD` — the JDBC URL and credentials issued by the database provider (keep them in the platform's secret settings, never in the repository).
- `FRONTEND_ORIGIN` — the exact frontend origin (scheme + host, no trailing slash), which drives CORS and the `Origin` checks.
- `BACKEND_BASE_URL` — the public backend URL, so stored image URLs are absolute and correct.
- `PORT` — read by the application; hosting platforms that inject a port are supported because `ServerConfig` reads it from the environment, and the server binds to `0.0.0.0`.

The frontend must be configured (in its own repository) with the backend base URL as its API base.

A health check can be pointed at `GET /api/health`, which does not touch the database (`/api/db-test` does). The repository contains no Render blueprint file, so health-check settings are configured in the Render dashboard, not in code.

Deployment limitations that follow from the implementation:

- **Uploads are on ephemeral disk.** On platforms with a temporary container filesystem, uploaded community photos and route cover images disappear on redeploy or restart, while their URLs remain in the database.
- **Sessions are in memory.** Restarting or redeploying the backend logs everyone out, and the app cannot run as multiple instances without sharing sessions.
- **Publishing lock is per-process.** Route ID generation is serialized only within a single instance.
- **Cross-site cookies.** The session cookie is `SameSite=Lax` and not `Secure`. A frontend and API on different registrable domains (as with Vercel and Render default domains) may not send the cookie on cross-site `fetch` requests. This README does not assert how that is handled in production.

This project has not been audited for production readiness.

---

## Authentication and Security

### Implemented

| Area | Implementation |
|------|----------------|
| Password storage | `PasswordUtil` shifts each character's code by +5 and compares the result. **This is a reversible transformation, not password hashing.** |
| Session tokens | 32 bytes from `SecureRandom`, Base64-URL encoded. |
| Session store | In-memory `ConcurrentHashMap` (token → user ID, expiry). Not persisted. |
| Session expiry | 24 hours; expired tokens are rejected on use and swept when new tokens are created. |
| Invalidation | Logout removes the token. Login first invalidates the session of any cookie presented with the request. |
| Cookie | `gg_session`; `HttpOnly`, `SameSite=Lax`, `Path=/api`, `Max-Age=86400`. **No `Secure` attribute.** Only login sets the cookie. |
| Authorization | `requireRole` (creator/admin endpoints) re-reads `role` and `is_active` from MySQL on every request. Community endpoints require a session and an active user. |
| Origin validation | State-changing community, creator and admin endpoints require `Origin == FRONTEND_ORIGIN`. Requests without an `Origin` header (e.g. plain `curl`) are rejected. |
| CORS | One allowed host (`FRONTEND_ORIGIN`) with credentials. |
| SQL injection | All SQL in the handlers uses `PreparedStatement` with bound parameters. |
| Input validation | Length, range, enum and format checks per endpoint (see [API reference](#api-endpoint-documentation)); JSON parse errors return `400`. |
| Image uploads | Content is detected with `ImageIO` (JPEG/PNG only), size ≤ 5 MB, dimensions limited, then **decoded and re-encoded**; files are saved under random UUID names. Request size is capped at 6 MB. |
| Secrets | DB credentials come from environment variables or a git-ignored properties file. Responses never include the stored password value. Cache-Control `no-store` is set on session, creator and admin responses. |

### Known weaknesses (not fixed here)

- Password "hashing" is trivially reversible (see above).
- `PUT /api/users/{userId}/profile` performs no authentication or ownership check.
- `GET /api/users/{userId}/profile` is public and includes email addresses.
- Origin checks are applied to write endpoints only, and profile update has none.
- Logout clears the server-side session, but its cookie-removal call uses `Path=/` while the cookie was set with `Path=/api`, so the browser cookie may remain (it is useless once invalidated).
- Signup returns a token in the response body that no endpoint accepts; session endpoints read the cookie only.
- Sessions are lost on restart; there is no rate limiting or login throttling.

Suggested fixes are listed under [Future improvements](#known-limitations-and-future-improvements).

---

## Error Handling and Data Integrity

**Responses.** Errors are JSON `{"status":"error","message":"..."}` with conventional status codes: `400` validation, `401` not logged in / bad credentials, `403` wrong role, inactive account or disallowed origin, `404` not found, `409` conflict (duplicate email, wrong submission state), `413` oversized cover image, `415` wrong content type or image type, `500` database or unexpected errors. Database error details are logged server-side and not returned to the client. `CreatorRoutes` wraps its handlers so that all failures follow this format; other modules handle errors inline.

**Transactions and rollback** (verified in code):

| Operation | Behavior |
|-----------|----------|
| Signup | `users` + role profile row inserted in one transaction; rolled back on failure. |
| Creator submit / resubmit | Submission and waypoints in one transaction; resubmit locks the row with `FOR UPDATE`. Uploaded file is deleted if the transaction does not commit. |
| Approve | Single transaction with row lock; rolled back on any error. |
| Direct publish | Route and waypoints in one transaction; image deleted if not committed. |
| Reject | One conditional `UPDATE` (state check in the `WHERE` clause). |
| Posts, likes, comments, bookmarks | Each is a single statement (auto-commit); a saved photo is removed if the post insert fails. |

**Constraints.** Unique email; unique `riders.license_no`; composite primary keys on likes and bookmarks (duplicate likes/bookmarks are absorbed with `ON DUPLICATE KEY UPDATE`); unique `published_route_id`; foreign keys with the cascade / set-null rules listed in [Database Design](#database-design). A duplicate-email signup is reported as `409` based on SQLSTATE `23000`, which covers any integrity violation, not only a duplicate email.

**Concurrency.** Approve and direct publish are serialized by a JVM-level lock plus a row lock, which protects a single server instance only. There is no optimistic locking.

---

## Testing and API Verification

No automated tests are present in the repository (no `src/test` sources), so verification is manual. Replace the host with `http://localhost:7070` for a local server. Write endpoints need an `Origin` header equal to `FRONTEND_ORIGIN`.

```bash
BASE=http://localhost:7070
ORIGIN=http://localhost:5173
```

1. **Health and database**

   ```bash
   curl $BASE/api/health
   curl $BASE/api/db-test
   ```

2. **Routes**

   ```bash
   curl $BASE/api/routes
   curl $BASE/api/routes/route-1
   curl $BASE/api/routes/route-1/reviews
   ```

3. **Authentication flow**

   ```bash
   curl -c rider.txt -X POST $BASE/api/auth/login -H "Content-Type: application/json" \
     -d '{"email":"<email>","password":"<password>"}'
   curl -b rider.txt $BASE/api/auth/me
   curl -b rider.txt -X POST $BASE/api/auth/logout
   ```

4. **Community**

   ```bash
   curl -b rider.txt -X POST $BASE/api/community/posts -H "Origin: $ORIGIN" -H "Content-Type: application/json" \
     -d '{"content":"Test post"}'
   curl -b rider.txt -X POST $BASE/api/community/posts/1/like -H "Origin: $ORIGIN"
   curl -b rider.txt -X POST $BASE/api/community/posts/1/comments -H "Origin: $ORIGIN" \
     -H "Content-Type: application/json" -d '{"comment_text":"Nice!"}'
   curl -b rider.txt -X POST $BASE/api/community/posts/1/bookmark -H "Origin: $ORIGIN"
   curl -b rider.txt $BASE/api/community/bookmarks
   ```

5. **Creator submission.** Log in as a creator (`-c creator.txt`) and use the multipart example in [Examples](#examples); then `GET /api/creator/routes`.

6. **Admin workflow.** Log in as an admin (`-c admin.txt`; demo data provides admin accounts for local development), then:

   ```bash
   curl -b admin.txt $BASE/api/admin/stats
   curl -b admin.txt "$BASE/api/admin/submissions?status=pending"
   curl -b admin.txt -X POST $BASE/api/admin/routes/1/approve -H "Origin: $ORIGIN"
   curl $BASE/api/routes        # the published route now appears
   ```

The same requests work in Postman: enable cookie handling, log in first, and add an `Origin` header to write requests.

---

## Known Limitations and Future Improvements

**Limitations found in the current code**

- Reversible password transformation instead of a real hash.
- Profile update lacks authentication and ownership checks; profile read exposes emails.
- In-memory sessions (lost on restart, single instance only).
- Uploads stored on local disk.
- No automated tests.
- Session cookie lacks `Secure`, and logout's cookie-removal path differs from the cookie's path.
- `routes.rating` and `riders_count` are stored values and are not updated from community activity.
- `description` and waypoint `visit_time` are stored for published routes but not returned by `GET /api/routes*`.
- `resources/db.properties.example` names a different database than `schema.sql`.
- `model`, `dao` and `enums` packages are not used by the REST handlers.
- `CommunityRoutes` and `CreatorRoutes` are large single files with duplicated validation and image-handling logic.

**Future improvements (not implemented)**

- Strong password hashing (e.g. bcrypt or Argon2) with a migration path for existing accounts.
- Authenticate and authorize profile updates; limit public profile fields.
- Persistent session storage and `Secure` / appropriate `SameSite` cookie settings for cross-site hosting.
- Persistent image storage (object storage or a mounted volume).
- Automated unit and integration tests.
- API pagination (list endpoints return all rows).
- JDBC connection pooling.
- Rate limiting and login throttling.
- Structured logging.
- OpenAPI / Swagger documentation.
- Admin tools for editing and removing published routes.

---

## Contributing

1. Fork the repository (or clone it if you have access): `https://github.com/highkarta/ggbackend`.
2. Create a feature branch: `git checkout -b feature/<short-description>`.
3. Follow the existing conventions: package layout under `api/`, `util/`, etc.; prepared statements for all SQL; the `{"status": ..., "message": ...}` JSON shape.
4. Run and test locally (see [Local Installation and Setup](#local-installation-and-setup) and [Testing](#testing-and-api-verification)).
5. Make focused commits with meaningful messages.
6. Open a pull request describing the change and how you tested it.

Do not commit database credentials (`resources/db.properties`, `.env*`), uploaded files, or build artifacts (`target/`, `classes/`).

---

## License and Acknowledgments

No license file is present in this repository, so no license is granted by this README. Contact the repository owner before reusing the code.

Commit authors recorded in the Git history: Harnoor Singh, Jagrit Jain and Kartavya.
