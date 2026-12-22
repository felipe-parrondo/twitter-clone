# Chirp

A Twitter clone: a Spring Boot REST API, a React web app and PostgreSQL.

People register, write tweets of up to 280 characters, follow each other, like tweets, search for people, and
get notified about new followers and likes. The layout is designed for phones first and grows to tablet and
desktop.

<p>
  <img src="docs/desktop.png" alt="The timeline on a desktop screen" height="380">
  <img src="docs/phone.png" alt="The timeline on a phone" height="380">
  <img src="docs/phone-profile.png" alt="A profile on a phone" height="380">
</p>

- [Runbook](#runbook)
- [Technical decisions](#technical-decisions)
- [Known trade-offs and limitations](#known-trade-offs-and-limitations)
- [How AI tools were used](#how-ai-tools-were-used)

---

## Runbook

There are two ways to run the app. **Option A** needs only Docker. **Option B** runs the code directly, for
development.

### Prerequisites

| Tool | Version | Needed for |
|---|---|---|
| Git | any recent | both |
| Docker with Compose v2 | Docker 25 or later (tested with 28.1.1 and Compose 2.35.1) | both, and all API tests |
| Java JDK | 21 | option B |
| Node.js | 24 (22 and older, and 23, are not supported) | option B, and browser tests |

Docker must be running. Maven is not needed: the repository includes its wrapper.

The app uses ports **5173** and **5432**, plus **8080** in option B. To change them, see
[Environment variables](#environment-variables).

### Get the code

```bash
git clone https://github.com/felipe-parrondo/twitter-clone.git
cd twitter-clone
cp .env.example .env
```

These commands also work in PowerShell. The values in `.env.example` are ready to use as they are.

### Option A: everything in Docker

```bash
docker compose up --build -d
```

This builds both apps, creates the database, fills it with sample data and starts everything. The first run
takes a few minutes, mostly downloads. When the command returns, open **<http://localhost:5173>** and
[log in](#sample-accounts).

To stop, keeping the data:

```bash
docker compose down
```

To stop and delete the data, so that the next start seeds it again:

```bash
docker compose down -v
```

### Option B: development mode

If option A is running, stop it first with `docker compose down`, because both use the same ports.

**1. Start the database** (from the repository root):

```bash
docker compose up -d --wait db
```

**2. Seed it.** This creates the tables, adds the sample data and exits. If there are users already, it changes
nothing.

macOS or Linux:

```bash
cd backend
./mvnw spring-boot:run "-Dspring-boot.run.profiles=seed"
```

Windows (PowerShell):

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=seed"
```

**3. Start the API**, in the same terminal. It is ready when it prints `Started TwitterApplication`.

macOS or Linux:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

**4. Start the web app**, in a second terminal, from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

Open **<http://localhost:5173>**. The web app reloads when you edit it. Restart the API after changing Java code.

### Sample accounts

| Email | Password |
|---|---|
| `lucia@chirp.test` | `chirp-demo-2026` |

Eleven more accounts share that password, such as `tomasr@chirp.test`, `priya_n@chirp.test` and
`yuki_t@chirp.test`. The email is always the username followed by `@chirp.test`. To see notifications arrive,
log in as two people in two browsers.

### Run the tests

Docker must be running. No test touches your development database.

**API** (unit, integration and end-to-end tests, then the coverage check):

macOS or Linux:

```bash
cd backend
./mvnw verify
```

Windows (PowerShell):

```powershell
cd backend
.\mvnw.cmd verify
```

The build fails below 85% line or branch coverage. The report is at `backend/target/site/jacoco/index.html`.

**Web app** (from the repository root):

```bash
cd frontend
npm ci
npm run lint
npm test
```

**Browser tests** (from the repository root). They build and start a separate copy of the whole stack on port
4173, then remove it:

```bash
cd e2e
npm ci
npx playwright install chromium
npm test
```

### Environment variables

Docker Compose, the API and the web dev server all read the `.env` file at the repository root. Every variable
has the default shown here, which is also its value in [.env.example](.env.example).

| Variable | Default | Meaning |
|---|---|---|
| `POSTGRES_DB` | `chirp` | Database name |
| `POSTGRES_USER` | `chirp` | Database user |
| `POSTGRES_PASSWORD` | `chirp-local-only` | Database password. Use your own anywhere but your machine |
| `POSTGRES_HOST` | `localhost` | Where the API finds the database. Docker Compose sets its own |
| `POSTGRES_PORT` | `5432` | Port the database uses on your machine |
| `API_PORT` | `8080` | Port the API uses in option B |
| `WEB_PORT` | `5173` | Port the web app uses |
| `SESSION_COOKIE_SECURE` | `false` | Set to `true` wherever the app is served over HTTPS |

### If something goes wrong

| Problem | Fix |
|---|---|
| `port is already allocated`, or `Port 5173 is already in use` | Stop what is using it, or change the port in `.env` |
| The API cannot connect to the database | Run `docker compose up -d --wait db` |
| `password authentication failed` | The database keeps the password it was created with. Run `docker compose down -v` to recreate it, which deletes its data |
| API tests report that no Docker environment was found | Start Docker |

---

## Technical decisions

### Why this stack

- **Spring Boot 4 and Java 21.** Most of this app is rules about who may do what to which data. Spring Security
  covers sessions, CSRF and password hashing with code that has been attacked for years, so only the
  app-specific parts are written here.
- **PostgreSQL.** Follows and likes are relations with uniqueness rules, which is what a relational database is
  for. Tests run against the same version as development, through Testcontainers, not an in-memory stand-in.
- **React, TypeScript and Vite.** The timeline is interactive: it scrolls endlessly, likes respond at once, and
  one tweet can appear in several lists. TanStack Query manages that shared server data.
- **Flyway** owns the schema as versioned SQL. Hibernate only checks that it matches.

### How the code is organised

```
backend/    API, packaged by feature: auth, user, tweet, follow, like, notification, seed, common
frontend/   Web app, by feature: auth, tweets, users, notifications, plus shared components and lib
e2e/        Browser tests
docs/       Implementation plan and screenshots
```

Each API feature has a controller for HTTP, a service for rules and transactions, and a repository for queries.
Every error has the same shape (`ProblemDetail`, RFC 9457), with messages per field where they apply.

### The follow graph and the timeline

`follows` has one row per follow: who follows, who is followed, and when. The pair is the primary key, so the
database itself rules out duplicates, and a check constraint rules out following yourself.

**The timeline is assembled when it is read.** One query takes the tweets written by you or by anyone you
follow, newest first. Following or unfollowing therefore takes effect at once, and nothing needs to be copied or
repaired. The alternative is to write every tweet into each follower's timeline as it is posted. That reads
faster with millions of users, but it makes unfollowing, deleting and very popular accounts much harder. It is
the first thing to revisit at scale.

Your own tweets are included, which goes slightly beyond the brief: people expect to see what they just posted.

**Pages use a cursor**, the time and id of the last tweet seen, rather than a page number. With page numbers, a
tweet posted while you scroll would push the others down and show you one of them twice.

**Like counts are counted in the same query** that reads the tweets. There is no query per tweet, and no stored
counter that could drift from the truth.

**Following and liking use `PUT` and `DELETE`**, and repeating either changes nothing. The database ignores the
duplicate, so two simultaneous clicks are safe without locking.

### Authentication

Logging in creates a session stored in PostgreSQL. The browser gets only a random id, in a cookie that scripts
cannot read (`HttpOnly`, `SameSite=Lax`).

- **Why not JWT?** A signed token stays valid until it expires, so logging out does not really end it unless the
  server also keeps a list of revoked tokens. Deleting a session row ends access immediately, and nothing
  sensitive is within reach of a script.
- **Passwords** are hashed with BCrypt. It reads only the first 72 bytes, so longer passwords are refused rather
  than silently cut. The hash is never stored in the session.
- **CSRF**: every write must repeat a token from a cookie in a header, which another site cannot do.
- **Session fixation**: the session id changes at login.
- **Private by default**: every route needs a session unless it is on a short public list.
- **No account probing at login**: an unknown email and a wrong password get the same answer.

The web app and the API share one origin, through Vite's proxy in development and nginx in Docker. That is why
cookies work without any CORS configuration.

### Counting to 280

A tweet's length is counted in Unicode code points in the browser, the API and the database. By default Java and
JavaScript count most emoji as two characters while PostgreSQL counts one, so the three would disagree.

### Bonus features

**Docker**: one command starts the whole stack, including sample data.

**Notifications** were left open in the brief. These are the choices made:

- You are notified about new followers and new likes, never about your own actions.
- Undoing the action takes its notification back, and there is at most one per action. Repeatedly liking and
  unliking cannot spam anyone.
- Opening the page marks as read only what was on it. Anything that arrives meanwhile stays unread, and new
  items stay highlighted while you read them.
- Follows and likes publish events that the notification code listens to, so neither knows notifications exist.
- The badge checks for news every 30 seconds. For a counter, that is simpler and sturdier than an open
  connection.

### Testing

- **API**: unit tests cover validation, cursors and domain rules. Integration tests call every endpoint against a
  real PostgreSQL. An end-to-end test registers, logs out and logs back in over real HTTP.
- **Web app**: tests use the app as a person would, by labels and roles, with only the network simulated.
- **Browser**: the main flows run at phone, tablet and desktop sizes against the real Docker stack.

---

## Known trade-offs and limitations

- **No limit on login attempts.** A public deployment would need one.
- **No email verification or password reset**, since the app sends no email. Registration does reveal whether an
  email is already in use.
- **The timeline does not update by itself.** New tweets appear when you return to it or reload.
- **Search reads the whole users table.** That is fine for thousands of people; beyond that it needs a trigram
  index. It shows the best 20 matches.
- **Usernames cannot be changed**, which keeps links and sessions simple.
- **Replies, images and live updates** from the optional list are not built.

---

## How AI tools were used

The app was built with **Claude Code** (Claude Opus 5.6).

1. **Plan first.** The brief became [an implementation plan](docs/PLAN.md) with the schema, API, tests and commit
   order. The stack was chosen and the plan approved before any code was written.
2. **Written conventions.** [CLAUDE.md](CLAUDE.md) records how code, tests and commits are done here. That kept
   the features consistent with each other.
3. **One feature at a time**, each with its tests, checked before it was committed.
4. **Checked in a real browser**, not only by unit tests. That found problems the faster tests had missed. A
   timer in the search page could undo a click on another link. A tweet posted while the timeline was loading
   did not show up. A blank email got one of two messages at random. Each has its own `fix` commit.

Commits written with the tool carry a `Co-Authored-By` line.
