# JobRadar

[![CI](https://github.com/naman2108/jobradar/actions/workflows/ci.yml/badge.svg)](https://github.com/naman2108/jobradar/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

One list of every remote job posted in the last 7 days, pulled from several job boards, with a secure account system.
Sign in, filter by keyword, location, date and board, then click **Apply** to open the original posting.

**Stack:** Spring Boot 3 (Java 17) · Angular 17 · MySQL 8 · Docker Compose

**Every job posted in the last 7 days, from job boards and company career pages, in one fast, searchable list.**
Built end to end with Spring Boot, Angular and MySQL, and runs with a single command.

## The problem

Looking for a job means checking a dozen sites, scrolling past reposts and listings that went stale weeks ago.
JobRadar answers one question: **what was posted this week that matches me?** It pulls openings from several sources in parallel,
removes duplicates, sorts newest first, and sends you straight to the original posting to apply.

## Highlights

- **Many sources, one list.** Adzuna India, company career pages (Greenhouse and Lever) and remote job boards (Remotive, Arbeitnow, RemoteOK, Jobicy).
- **Fresh by design.** Only jobs from the last 1 to 7 days appear. Each row has a 7-tick freshness meter, so you see at a glance whether a job was posted today or six days ago.
- **Built for India.** The default location filter is India and matches Bengaluru, Pune, Hyderabad and other cities, and career-page sources keep only India-based roles.
- **Resilient.** Sources are fetched in parallel with their own timeouts. If one site is slow or down, the rest still load, and results are cached so the sites are not hit on every search.
- **Secure accounts.** Registration, login and forgot/reset password. Passwords are BCrypt-hashed, sessions use JWT, and reset tokens are single-use, expire in 30 minutes and are stored only as SHA-256 hashes. The reset endpoint never reveals whether an email is registered.
- **Easy to run and ship.** `docker compose up` starts the database, API and UI. GitHub Actions builds every push and publishes container images.

## How it is built

```mermaid
flowchart LR
  U[Browser: Angular app] -->|/api| N[nginx]
  N --> A[Spring Boot API]
  A --> DB[(MySQL: users, reset tokens)]
  A --> P1[Adzuna India API]
  A --> P2[Greenhouse and Lever career pages]
  A --> P3[Remote job boards]
```

| Layer | Technology |
|---|---|
| Frontend | Angular 17 (standalone components, signals, HTTP interceptor, route guard) |
| Backend | Java 17, Spring Boot 3, Spring Security, Spring Data JPA, Bean Validation |
| Database | MySQL 8 |
| Auth | JWT, BCrypt, hashed single-use reset tokens |
| DevOps | Docker Compose, nginx, GitHub Actions, GitHub Container Registry |

## Design decisions

| Decision | Why |
|---|---|
| Public job APIs instead of scraping HTML | Sites like LinkedIn, Indeed and Naukri forbid scraping and block it, so scrapers break within days. Public feeds are allowed, stable and fast. |
| A `JobProvider` interface | Adding a source means writing one class. Spring discovers it automatically and it appears in the board filter. |
| Failure isolation per source | `CompletableFuture` with a fallback means one failing site never breaks the whole page. |
| In-memory cache (60 min, configurable) | One instance and a small data set, so no Redis needed. It also protects free API quotas. |
| Jobs are not stored in the database | They go stale within days, so fetching live with a cache avoids sync jobs and clean-up logic. |
| nginx proxies `/api` to the backend | The browser sees one origin, so no CORS setup in production and the API port is not exposed. |

## What it does

- Register, log in, and reset a forgotten password.
- Search by keyword, location, job board and posting date (24 hours to 7 days).
- Click **Apply now** to open the original posting in a new tab.

## Roadmap

Saved jobs and an applied-jobs tracker, a daily email digest of new matches, a scheduled background refresh, Flyway migrations, rate limiting on login, and an httpOnly cookie for the token.

## Getting jobs in India

Out of the box you only get the remote-job boards, which have few Indian roles. For India, set up these two sources:

1. **Adzuna India** (job search engine with an official API). Sign up free at https://developer.adzuna.com, create an app, then put
   `ADZUNA_APP_ID` and `ADZUNA_APP_KEY` in `.env`. Change `ADZUNA_QUERIES` to the roles you want, for example
   `java developer,spring boot,backend engineer`. Free keys have usage limits, so results are cached for 60 minutes (`JOBS_CACHE_MINUTES`).
2. **Company career pages.** Many companies publish their openings as public JSON through Greenhouse or Lever. Open a company's careers page:
   - if the link is `boards.greenhouse.io/<name>` (or `job-boards.greenhouse.io/<name>`), add `<name>` to `GREENHOUSE_BOARDS`;
   - if it is `jobs.lever.co/<name>`, add `<name>` to `LEVER_COMPANIES`.
   Only roles located in India are kept. A name that doesn't exist is skipped and logged as a warning.

Restart after changing `.env`: `docker compose up -d --build`. Defaults are examples, and some may be wrong or out of date. Check the logs for `skipped` warnings.

Not supported: Naukri, LinkedIn, Indeed and Foundit have no open job API and forbid scraping, so they are not included.

---

## Quick start (any machine with Docker)

Needs only [Docker Desktop](https://www.docker.com/products/docker-desktop/) (or Docker Engine + Compose).

```bash
cp .env.example .env        # Windows PowerShell: copy .env.example .env
# open .env and change DB_PASSWORD, DB_ROOT_PASSWORD and JWT_SECRET
docker compose up --build
```

First build takes a few minutes. Then open **http://localhost** (change the port with `WEB_PORT` in `.env`).

Stop: `Ctrl+C`, then `docker compose down`. Add `-v` to also delete the database volume.

### Forgot password without an email server

By default (`MAIL_ENABLED=false`) no email is sent. The reset link is printed in the backend log:

```bash
docker compose logs backend | grep "DEV MAIL"
```

Paste that link into your browser. To send real emails, set `MAIL_ENABLED=true` and the `MAIL_*` values in `.env`
(for Gmail use `smtp.gmail.com`, port 587 and an [App Password](https://support.google.com/accounts/answer/185833)).

---

## Run without Docker (development)

Needs Java 17, Maven 3.9+, Node 20+ and a MySQL server.

1. **Database** (easiest is to run only MySQL in Docker): `docker compose up -d db`
   Using your own MySQL instead? Create a database called `jobradar` and set `DB_USER` / `DB_PASSWORD` env vars.
2. **Backend**
   ```bash
   cd backend
   mvn spring-boot:run          # http://localhost:8080
   ```
3. **Frontend**
   ```bash
   cd frontend
   npm install
   npm start                    # http://localhost:4200 (proxies /api to port 8080)
   ```

Tables are created automatically on first start (`spring.jpa.hibernate.ddl-auto=update`).

---

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `3306`, `jobradar` | MySQL location |
| `DB_USER`, `DB_PASSWORD` | `jobradar`, `jobradar_pass` | MySQL login |
| `JWT_SECRET` | dev value | Signs login tokens. **Use 32+ random characters in production.** |
| `FRONTEND_URL` | `http://localhost:4200` | Base of the link inside reset emails |
| `CORS_ORIGINS` | `http://localhost:4200,http://localhost` | Allowed browser origins |
| `ADZUNA_APP_ID`, `ADZUNA_APP_KEY` | empty | Enables Indian jobs from Adzuna |
| `ADZUNA_QUERIES` | `software engineer,java developer,full stack developer` | Searches sent to Adzuna |
| `GREENHOUSE_BOARDS`, `LEVER_COMPANIES` | examples | Company career pages to read |
| `JOBS_CACHE_MINUTES` | `60` | How long fetched jobs are reused |
| `MAIL_ENABLED` | `false` | `true` sends real email, `false` logs the link |
| `MAIL_HOST/PORT/USERNAME/PASSWORD/FROM` | empty | SMTP settings |

## API

| Method | Path | Auth | Body / params |
|---|---|---|---|
| POST | `/api/auth/register` | no | `name, email, password` |
| POST | `/api/auth/login` | no | `email, password` returns `token` |
| POST | `/api/auth/forgot-password` | no | `email` |
| POST | `/api/auth/reset-password` | no | `token, password` |
| GET | `/api/jobs` | Bearer token | `q, location, source, days (1-7), page, size` |
| POST | `/api/jobs/refresh` | Bearer token | force re-fetch (results are cached 15 min) |
| GET | `/actuator/health` | no | health check |

---

## How the code fits together (read this to understand the project)

```
jobradar/
├── docker-compose.yml        MySQL + backend + frontend (nginx)
├── backend/                  Spring Boot
│   └── src/main/java/com/jobradar/
│       ├── JobRadarApplication.java
│       ├── user/             User and PasswordResetToken entities + repositories (MySQL tables)
│       ├── auth/             register / login / forgot / reset: controller -> service -> DTOs
│       ├── security/         SecurityConfig (rules, BCrypt, CORS), JwtService, JwtAuthFilter
│       ├── mail/             MailService (SMTP or console log)
│       ├── config/           shared HTTP client with timeouts
│       └── jobs/             JobController, JobService (merge, cache, filter) and providers/*
└── frontend/                 Angular 17 (standalone components)
    └── src/app/
        ├── core/             AuthService, JobService, interceptor (adds token), guard (protects /)
        └── pages/            login, register, forgot, reset, jobs
```

**Login flow.** `POST /api/auth/login` checks the password with `BCryptPasswordEncoder.matches` and returns a signed JWT.
Angular stores it, the interceptor adds `Authorization: Bearer <jwt>` to every API call, and `JwtAuthFilter` validates it.

**Forgot-password flow.** `forgotPassword` creates a random token, emails the raw token, and saves only its SHA-256 hash.
`resetPassword` hashes the submitted token, finds it, checks it is unused and not expired, then stores a new BCrypt hash.
The API replies the same way whether or not the email exists, so nobody can probe for registered addresses.

**Jobs flow.** `JobService` asks every `JobProvider` in parallel, merges and de-duplicates the results, caches them for 15 minutes,
then filters by date, keyword, location and board, sorts newest first and returns one page.

**Production serving.** In Docker, nginx serves the Angular build and forwards `/api/*` to the backend, so the browser talks to
a single origin (no CORS trouble).

### Add another job source

Create a class in `backend/src/main/java/com/jobradar/jobs/providers/`:

```java
@Component
public class MySiteProvider implements JobProvider {
    public String name() { return "MySite"; }
    public List<JobDto> fetch() { /* call the API, map each item to a JobDto */ }
}
```

Nothing else to change: it shows up in the board filter automatically. Sites with an official API (Adzuna, The Muse, USAJobs)
are good next candidates.

---

## Deploy from GitHub (no building on the server)

Every push to `main` runs **CI** (backend build, frontend build) and **Publish Docker images**, which pushes
`ghcr.io/naman2108/jobradar-backend` and `ghcr.io/naman2108/jobradar-frontend` to GitHub Container Registry.
On any server with Docker:

```bash
git clone https://github.com/naman2108/jobradar.git && cd jobradar
cp .env.example .env          # set strong secrets, FRONTEND_URL=https://your-domain.com
docker compose -f docker-compose.prod.yml up -d
```

GitHub Pages cannot host this project because it needs a running Java server and a database, so the app itself must run on a server or VM.

## Deploy to a server

1. Get a Linux VPS (any provider), install Docker, and clone your repo.
2. `cp .env.example .env`, then set strong secrets and `FRONTEND_URL=https://your-domain.com`.
3. `docker compose up -d --build`
4. Put HTTPS in front (Caddy or Nginx with Let's Encrypt) pointing at port 80 of this stack, or set `WEB_PORT=8080` and proxy to it.
5. Set `MAIL_ENABLED=true` with real SMTP settings so reset emails are delivered.

Before going public also consider: rate limiting on `/api/auth/*`, a stricter password policy, and moving the JWT to an httpOnly cookie.

## Ideas to extend

Saved jobs and "applied" tracker per user, email digest of new jobs, company blocklist, dark mode, Flyway migrations instead of `ddl-auto=update`.
