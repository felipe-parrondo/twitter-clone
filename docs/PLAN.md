# Twitter clone: implementation plan

React single-page app, Spring Boot REST API, PostgreSQL. One repository, two apps.

## 1. Stack and versions

| Part | Choice | Reason |
|---|---|---|
| Runtime | Java 21 | LTS |
| API | Spring Boot 4.1.4, Maven wrapper | 4.1 has had several patch releases; 4.2 is newer than we need |
| Persistence | Spring Data JPA, Flyway | Schema is versioned SQL; Hibernate only validates it |
| Database | PostgreSQL 17, in Docker | Same engine in dev, tests and Compose |
| Web | React 19, Vite 8, TypeScript 7.1, oxlint | Current Vite defaults |
| Server state | TanStack Query 5 | Infinite scroll, cache updates, optimistic likes |
| Routing, styling | React Router 8, Tailwind 4 | Tailwind's `sm` (640px) and `lg` (1024px) are the breakpoints in the brief |
| Node | **24 LTS** | Vitest 5 needs 22.12+, 24 or 26+, and does not support 23 |

## 2. Repository layout

```
backend/    src/main/java/.../{auth,user,tweet,follow,like,notification,live,seed,common}
frontend/   src/{features/{auth,tweets,users,notifications,live},components,lib,test}
e2e/        Playwright
docker-compose.yml   .env.example   README.md   CLAUDE.md   .github/workflows/ci.yml
```

Code is packaged by feature. Each backend feature is controller, service, repository, and record DTOs.
Entities never leave the service layer. Errors use `ProblemDetail`, with a field-to-message map for validation.

## 3. Data model

| Table | Columns | Constraints and indexes |
|---|---|---|
| `users` | id, email, username, display_name, bio, password_hash, created_at | email and username stored lower-case, checked and unique; bio up to 160 |
| `tweets` | id, author_id, parent_id (nullable), content, image_width, image_height, created_at | content up to 280, and either text or an image; index `(author_id, created_at desc, id desc)`; replies are deleted with their parent |
| `tweet_images` | tweet_id, jpeg | one per tweet at most; deleted with the tweet |
| `follows` | follower_id, followee_id, created_at | primary key on the pair; check that they differ; index `(followee_id)` |
| `likes` | user_id, tweet_id, created_at | primary key on the pair; index `(tweet_id)`; cascades when the tweet is deleted |
| `notifications` | id, recipient_id, actor_id, type, tweet_id (nullable), created_at, read_at | unique `(recipient, actor, type, tweet)` with `NULLS NOT DISTINCT` |

Spring Session's tables are added in a Flyway migration too.

## 4. Design decisions

**Authentication: server-side sessions, not JWT.** Sessions live in PostgreSQL through Spring Session. The
browser holds an `HttpOnly`, `SameSite=Lax` cookie, so logout really revokes access and no token is exposed to
JavaScript. CSRF protection uses Spring Security's SPA mode. The session id changes at login. Passwords use
BCrypt, which reads only 72 bytes, so longer passwords are rejected.

**Same origin everywhere.** Vite proxies `/api` in development and nginx does it in Docker. No CORS setup.

**Private by default.** Everything except register and login needs a session. Unauthenticated calls get 401.
Deleting someone else's tweet gets 403.

**Timeline: assembled when read.** One query selects tweets by the user and the people they follow, newest
first. Including your own tweets goes slightly beyond the brief, so that a new tweet appears straight away. The
README notes precomputed timelines as the option at larger scale.

**Pagination: cursor on `(created_at, id)`.** Offsets repeat or skip rows when tweets arrive mid-scroll.

**Like counts: counted when read.** The page query returns count and "liked by me" together, so there is no
query per tweet and no stored counter to drift.

**Follow and like: `PUT` and `DELETE`.** Repeating either is harmless, including on a double click.

**280 characters means Unicode code points** in the browser, the API and PostgreSQL. Otherwise one emoji
counts as two in Java and JavaScript but one in the database.

**Search:** case-insensitive match on username or display name, with `%` and `_` escaped. A blank search lists
people, so a new user has someone to follow.

**Notifications (bonus):** new follower, like and reply. None for your own actions. Undoing the action removes the
notification, so toggling cannot spam anyone. Opening the page marks what it shows as read. Follow, like and reply
publish an application event, so none of them depends on the notification code.

**Replies (bonus):** a tweet with a parent. They appear on the parent's page and on profiles, not in the timeline.

**Images (bonus):** made smaller in the browser, then decoded and encoded again as JPEG by the API, which removes
metadata. Stored in PostgreSQL, apart from the tweets.

**Live updates (bonus):** server-sent events that say what changed, never the content. New tweets wait behind a
button.

## 5. API

| Method and path | Purpose |
|---|---|
| `POST /api/auth/register`, `/login`, `/logout`; `GET /api/auth/me` | Authentication |
| `GET /api/users?query=` | Search |
| `GET /api/users/{username}`; `PUT /api/users/me` | View a profile, edit your own |
| `GET /api/users/{username}/tweets`, `/followers`, `/following` | Profile lists, paginated |
| `PUT`, `DELETE /api/users/{username}/follow` | Follow, unfollow |
| `GET /api/timeline?cursor=` | Home timeline |
| `POST /api/tweets` (a form); `DELETE /api/tweets/{id}` | Create a tweet or reply, delete |
| `GET /api/tweets/{id}/thread`, `/replies`, `/image` | A conversation, its replies (paginated), an image |
| `PUT`, `DELETE /api/tweets/{id}/like` | Like, unlike |
| `GET /api/notifications`, `/unread-count`; `POST /api/notifications/read` | Notifications |
| `GET /api/events` | Live updates, as a stream |

## 6. Screens

`/login`, `/register`, `/` (timeline and composer), `/compose` (phones), `/t/:id` (conversation), `/search`,
`/notifications`, `/u/:username`, `/u/:username/followers`, `/u/:username/following`, `/settings/profile`.

- Under 640px: one column, bottom navigation, floating compose button.
- 640 to 1024px: icon rail and content column.
- Over 1024px: labelled sidebar, content, and a right column with people to follow.

Every list has loading, empty, error and end-of-list states. Avatars are initials on a colour derived from the
username.

## 7. Tests

| Level | Tools | Covers |
|---|---|---|
| Backend unit | JUnit, Mockito | Code-point length, username and password rules, cursor encoding, service rules |
| Backend integration | Spring Boot Test, Testcontainers | Every endpoint: success, 400, 401, 403, 404, 409; pagination with equal timestamps; double like and double follow |
| Backend end to end | Real server on a random port | Register, me, logout, 401, login; CSRF rejection; session id changes at login |
| Frontend integration | Vitest, Testing Library, MSW | Login, create tweet, follow, like with rollback on failure, protected route redirect |
| Browser end to end | Playwright, phone, tablet and desktop sizes | Full authentication flow, then tweet, follow and like |

JaCoCo fails the build below 85% line coverage. The brief says 80% in section 5.1 but 85%+ in the rubric, so 85%
is the floor and 90% the target.

## 8. Commit sequence

Small commits on `main`, never squashed, each with its own tests and a passing build.

1. `chore: scaffold Spring Boot API and React app`
2. `docs: add CLAUDE.md conventions and implementation plan`
3. `chore: add PostgreSQL compose service, Flyway and .env.example`
4. `ci: run backend and frontend checks`
5. `feat(api): add user model and registration`
6. `feat(api): add session login, logout and route protection`
7. `test(api): cover the authentication flow end to end`
8. `feat(web): add app shell with mobile-first navigation`
9. `feat(web): add register, login and protected routes`
10. `feat(api): create and delete tweets`
11. `feat(api): add profiles and profile editing`
12. `feat(web): add profile page and tweet composer`
13. `feat(api): follow and unfollow, followers and following lists`
14. `feat(web): add follow button and follow lists`
15. `feat(api): add cursor-paginated home timeline`
16. `feat(web): add timeline with infinite scroll`
17. `feat(api): like and unlike tweets`
18. `feat(web): add optimistic like button`
19. `feat(api): search users` and `feat(web): add search page`
20. `feat: add realistic, repeatable seed data`
21. `feat(api): add notifications` and `feat(web): add notifications page and badge`
22. `test(e2e): cover main flows on mobile and desktop`
23. `feat: run the full stack with Docker Compose`
24. `fix` and `polish` commits from manual review
25. `docs: add runbook and technical decisions`
26. Once the required features are checked: replies, then images, then live updates, each as `feat(api)` and `feat(web)`

## 9. Seed and runbook

- 12 users, about 110 tweets spread over two weeks, uneven follows, cross-likes, and one documented demo login.
- The seed uses fixed randomness and does nothing if the data already exists.
- **Quick path:** `docker compose up --build` starts everything, seeded.
- **Development path:** database in Docker, API through the Maven wrapper, web through Vite, seed as its own command.
- Commands are given for both bash and PowerShell.

## 10. Definition of done

- [x] Every item in sections 4 and 5 of the brief works in the browser at 375px, 768px and 1280px
- [x] Backend coverage at or above 85%, all suites green locally and in CI
- [x] A fresh clone in an empty folder starts by following the README only, on both paths
- [x] `mvnw` has LF line endings and its executable bit (a common break when committing from Windows)
- [x] No secrets in the history; `.env.example` lists every variable
- [x] README covers all five technical-decision topics, including how AI tools were used
- [x] Repository is public, or the evaluators have access, and the code is on `main`

## 11. If time runs short

Cut in this order: notifications, then the right-hand desktop column, then the extra Playwright flows beyond
authentication. Do not cut required features, coverage, or the fresh-clone check.

Replies, images and live updates start only once everything in section 10 is done.
