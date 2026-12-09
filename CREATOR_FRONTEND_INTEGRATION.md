# Creator Backend — Frontend Integration

Backend: `http://localhost:7070/api`. Auth is the **unchanged** `gg_session` cookie (login, logout, `AuthUtil` and cookie attributes were not touched).

## Setup
1. Run `resources/creator_migration.sql` once in MySQL Workbench (schema `gear_and_ghats`).
2. Restart the backend (`mvn exec:java`).
3. Remove `VITE_CREATOR_MOCK` from `.env.local` to turn mock mode off.

## Roles and statuses
- Roles: `CREATOR`, `ADMIN` (existing values). Others get `403`; no session gets `401`; inactive accounts get `403`.
- `approval_status`: `pending`, `approved`, `rejected`.
- POST/PUT and admin POSTs require `Origin: http://localhost:5173` (else `403`), same as community posts.

## Creator endpoints
| Method | Path | Success |
|---|---|---|
| GET | `/creator/routes` | `200 {status, submissions: [...]}` |
| GET | `/creator/routes/{id}` | `200 {status, submission}` |
| POST | `/creator/routes` | `201 {status, submission}` (always `pending`) |
| PUT | `/creator/routes/{id}` | `200 {status, submission}` (rejected only, becomes `pending`) |

POST/PUT are `multipart/form-data`: part `payload` (JSON; a Blob is fine) and file part `cover_image` (JPEG/PNG, max 5 MB, required on POST; on PUT send it or send the stored `image_url` in `payload`).

Submission object: `submission_id, title, description, difficulty, terrain, distance_km, elevation_gain_m, est_time, best_season, image_url, waypoints[{name, latitude, longitude, description, type, time}], approval_status, admin_feedback, created_at, updated_at, reviewed_at, published_route_id`. Waypoints come back in route order.

Errors: `{ "status": "error", "message": "..." }` with `400` validation, `401`, `403`, `404` (missing or not yours), `409` wrong state, `413` image over 5 MB, `415` not a JPEG/PNG, `500`.

## Admin endpoints (not in the original handoff)
| Method | Path | Notes |
|---|---|---|
| GET | `/admin/routes/pending` | `{status, submissions}` with `creator_id`, `creator_name` added |
| GET | `/admin/routes/{id}` | `{status, submission}` |
| POST | `/admin/routes/{id}/approve` | no body; `{status, message, published_route_id, submission}`; `409` if not pending |
| POST | `/admin/routes/{id}/reject` | JSON `{ "feedback": "..." }` (required, max 1000); `409` if not pending |

## Required frontend adjustments
1. **Difficulty values**: the existing `routes` table uses `Easy`, `Intermediate`, `Advanced`, `Expert`. The handoff assumed `Easy/Moderate/Hard`; the backend accepts only the four existing values.
2. **Length limits** follow the existing `routes` columns: `title` 3–100 (handoff said 120), `est_time` max 50 (handoff said 60), `best_season` max 50 (handoff said 80). Other limits match the handoff.
3. Waypoint `type` must be one of the five handoff values (blank defaults to `Stop`).

## Images
Stored in `uploads/routes/<uuid>.jpg|png`, served at `http://localhost:7070/uploads/routes/<file>` (this is the `image_url` value). Files are re-encoded and renamed server-side. The URL is not login-protected; it is an unguessable UUID.

## Manual testing
1. Log in as a `CREATOR`, submit from `/creator`; status is `pending` and the route is not on Explore.
2. Log in as an `ADMIN` and call approve/reject (e.g. from the browser console with `credentials: 'include'`, or any API client sending the `gg_session` cookie and `Origin: http://localhost:5173`).
3. Approved: `published_route_id` is set (e.g. `route-13`) and `/RouteDetails/route-13` works.
4. Rejected: creator sees feedback, edits, resubmits, status returns to `pending`.
