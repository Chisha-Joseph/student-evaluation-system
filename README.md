# Student Comprehensive Evaluation & Conduct Credit Management System

Final project for **Software Project Training** (10-day individual project) — **Topic 6**, Advanced level.
Author: **Joseph Chisha (约瑟夫)** · Taizhou University.

A web system for the university *comprehensive quality evaluation* (综合素质测评) and *conduct credit*
process: students apply for bonus points with evidence, the **class representative** reviews their own
class (first tier), the **advisor** confirms the final points (second tier), and the system calculates
total scores, class / major rankings and exports the official Excel sheets.

---

## 1. Features

**Student**
- Submit a bonus application (category, title, description, requested points, semester, evidence file).
- Track status: pending class review → awaiting advisor → approved / rejected / returned for revision.
- Revise and resubmit a returned item; delete an item while it is still pending.
- See the itemised breakdown (base, bonus, deduction, total, class and major rank) and export a personal Excel report.

**Class representative**
- First-tier queue limited to **their own class**: approve, return for revision (comment mandatory) or reject.
- Class ranking of their class with Excel export.

**Advisor**
- Second-tier queue for assigned classes: confirm final points (may be lower than requested, never higher),
  reject, or batch-approve several items at once.
- Maintain base scores and deduction records per class and semester.
- Class and major rankings, both exportable / printable as Excel.

**Administrator**
- Maintain majors, classes (advisor + representative), accounts with four roles, scoring categories.
- Guard rails: a class with students, a major with classes, and the last administrator cannot be deleted.
- Global dashboard: accounts, classes, majors and application counts per workflow state.

**Cross-cutting**
- JWT authentication, BCrypt password hashes, method-level authorisation, service-level data isolation.
- Review audit trail: every decision is stored with stage, action, comment, reviewer and time.
- One scoring implementation shared by screens, rankings and exports, so numbers never disagree.
- English UI throughout, responsive Element Plus layout.

## 2. Roles and permissions

| Role | Sees | Can do |
| --- | --- | --- |
| STUDENT | own records, own class ranking position | submit / revise / delete own applications, read own breakdown, export own report |
| REP | own class only | first-tier decisions, class ranking + export |
| ADVISOR | assigned classes only | second-tier decisions, base scores, deductions, class & major rankings, exports |
| ADMIN | everything | organisation and account maintenance, all reviews and scores, exports |

## 3. Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | Vue 3.5 + Vite 8 + Element Plus 2.14 + Pinia + Vue Router 4 + Axios |
| Backend | Spring Boot 3.5 (Java 17), Spring Web, Spring Data JPA, Spring Security, JJWT 0.12 |
| Database | MySQL 8.4, `utf8mb4`, schema created by `db/init.sql` |
| Excel | Apache POI 5.3 (styled headers, merged title row) |
| File storage | Local disk `./uploads`, served as `/uploads/**` |
| Build | Maven 3.9 (wrapper included), npm |

## 4. Repository layout

```
student-evaluation-system/
├── backend/                  Spring Boot application (port 8080)
│   └── src/main/java/com/joseph/studenteval/
│       ├── config/           SecurityConfig, WebConfig, DataSeeder
│       ├── controller/       Auth, Admin, Meta, Application, Review, Score, Ranking, File, Stats
│       ├── dto/              request/response records
│       ├── entity/           8 JPA entities + enums
│       ├── exception/        BusinessException, GlobalExceptionHandler
│       ├── mapper/           DtoMapper
│       ├── repository/       Spring Data interfaces
│       ├── security/         JwtService, JwtAuthFilter
│       └── service/          business rules
├── frontend/                 Vue 3 SPA (port 5173, proxies /api and /uploads to 8080)
│   └── src/{api,stores,router,layouts,views,utils}
├── db/init.sql               schema + demo data (reproducible from scratch)
├── docs/
│   ├── 01-requirements.md    requirements, business rules, acceptance criteria
│   ├── 02-design.md          architecture, ER diagram, state machine, API, UI map
│   ├── 03-test-cases.md      40 test cases with the execution record
│   └── AI_USAGE_LOG.md       AI usage, AI-introduced bugs and fixes
└── README.md
```

## 5. Quick start

Requirements: JDK 17, Maven 3.9+, Node 20+, MySQL 8.

### 5.1 Database

```powershell
mysql -u root -p < db/init.sql
```

The script creates `student_eval` (utf8mb4), all 8 tables with constraints, and the demo dataset.
The backend also seeds the same data automatically the first time it starts against an empty schema
(`DataSeeder`), so this step can be skipped on a machine where the tables already exist.

### 5.2 Backend

The database password is **not committed** (public repository). Set it once per machine:

```powershell
setx DB_PASSWORD "your_mysql_root_password"
```

`setx` only affects new processes — reopen the terminal (and VS Code) afterwards, or export it for the
current shell only:

```powershell
$env:DB_PASSWORD="your_mysql_root_password"
```

```powershell
cd backend
mvn spring-boot:run          # or: .\mvnw.cmd spring-boot:run
```

Verify: <http://localhost:8080/api/health> → `{"status":"UP","app":"student-eval"}`

Optional environment variables: `DB_USERNAME` (default `root`), `UPLOAD_DIR` (default `./uploads`),
`JWT_SECRET` (default development key), `JWT_EXPIRATION_HOURS` (default `12`).

### 5.3 Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>, sign in with one of the accounts below.

Production build: `npm run build` → static files in `frontend/dist`.

## 6. Demo accounts

| Role | Username | Password | Scope |
| --- | --- | --- | --- |
| Administrator | `admin` | `admin123` | everything |
| Advisor | `advisor01` | `123456` | CS2101 |
| Advisor | `advisor02` | `123456` | SE2101 |
| Class representative | `rep01` | `123456` | CS2101 (5 students) |
| Class representative | `rep02` | `123456` | SE2101 (2 students) |
| Student | `stu001` … `stu005` | `123456` | CS2101 |
| Student | `stu006`, `stu007` | `123456` | SE2101 |

The seed also contains six applications covering every workflow state, base scores for all students
and one deduction record, so every screen has data on first login.

## 7. How scoring works

```
total = base score + Σ approved bonus − Σ deduction points
```

- Only applications with status `ADVISOR_APPROVED` contribute points.
- The approved points fall back to the requested points when the advisor did not change them.
- `base_score` is one row per (student, semester) and is upserted by the advisor.
- Deductions are stored as positive numbers and subtracted in the calculation only.
- Ranking: descending by total, ties share a rank, the next rank skips (`1, 2, 2, 4`).
- Class ranking stays inside one class; major ranking spans all classes of a major.

The formula exists in exactly one place (`ScoreService.computeRows`) and is reused by the ranking
tables, the personal breakdown and both Excel exports.

### Application state machine

```
PENDING_REP ──approve──► REP_APPROVED ──approve──► ADVISOR_APPROVED
     │  │                    │                          (counts)
     │  └──return──► RETURNED ──resubmit──► PENDING_REP
     └────reject───► REP_REJECTED ──approve/reject──► ADVISOR_APPROVED / ADVISOR_REJECTED
```

A returned item is the only state a student can edit; every transition writes a `review_log` row.

## 8. API overview

| Group | Endpoints |
| --- | --- |
| Auth | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/change-password` |
| Admin | `/api/admin/{majors,classes,users,categories}` (full CRUD, ADMIN only) |
| Meta | `GET /api/meta/{classes,my-classes,majors,categories,advisors,representatives}` |
| Applications | `GET /api/applications/mine`, `POST /api/applications`, `PUT /{id}/resubmit`, `GET /{id}`, `GET /{id}/logs`, `DELETE /{id}` |
| Reviews | `GET/POST /api/reviews/first-tier…`, `GET/POST /api/reviews/second-tier…`, `POST /api/reviews/second-tier/batch` |
| Scores | `GET /api/scores/class/{id}/students`, `POST /api/scores/base`, `GET/POST/DELETE /api/scores/deductions…`, `GET /api/scores/me`, `GET /api/scores/student/{id}` |
| Rankings | `GET /api/rankings/class`, `/major`, `/class/export`, `/student/export` |
| Files | `POST /api/files/upload` (PDF, image, Word, Excel, ZIP · max 10 MB) |
| Misc | `GET /api/stats/overview`, `GET /api/health` |

Every response error is `{"message": "..."}` with 400 (business rule), 401 (no token), 403 (role/scope)
or 500. Full request/response details: [docs/02-design.md](docs/02-design.md).

## 9. Documentation

| Document | Content |
| --- | --- |
| [docs/01-requirements.md](docs/01-requirements.md) | stakeholders, scope, FR/NFR, business rules, acceptance criteria |
| [docs/02-design.md](docs/02-design.md) | architecture, package layout, ER diagram, state machine, sequence flows, API, UI map, trade-offs |
| [docs/03-test-cases.md](docs/03-test-cases.md) | 40 test cases, execution record, defects found and fixed |
| [docs/AI_USAGE_LOG.md](docs/AI_USAGE_LOG.md) | AI tools, AI-produced modules, AI-introduced bugs and fixes, verification method |

## 10. Testing

- Manual test suite: [docs/03-test-cases.md](docs/03-test-cases.md) — authentication, isolation,
  workflow transitions, scoring, exports, organisation guards, UI checks.
- Quick API smoke test (backend running):

```powershell
$body = @{username="rep01";password="123456"} | ConvertTo-Json
$token = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body $body).token
Invoke-RestMethod -Uri "http://localhost:8080/api/rankings/class?classId=1&semester=2026-2027-1" -Headers @{Authorization="Bearer $token"}
```

- Compile check: `cd backend; mvn clean compile` · Frontend build: `cd frontend; npm run build`.

## 11. Development status

| Stage | Deliverable | Status |
| --- | --- | --- |
| Environment & repository | toolchain, GitHub repo, first commits | done |
| Requirement analysis | `docs/01-requirements.md` | done |
| System design | `docs/02-design.md` (ER, state machine, API, UI map) | done |
| Implementation — backend | 8 entities, 8 services, 9 controllers, JWT security, Excel export | done |
| Implementation — frontend | 16 pages, role-based navigation, full workflow UI | done |
| Database script | `db/init.sql` verified by restoring into an empty server | done |
| Testing | 40 cases executed, 5 defects found and fixed | done |
| Documentation | README + 4 documents | done |

## 12. Git workflow

The rubric requires continuous, incremental commits, so commit after each working feature:

```powershell
cd "C:\Users\ASUS\Desktop\Joseph\Final Pj AS\student-evaluation-system"
git add -A
git commit -m "feat(review): add class representative first-tier approval"
git push
```

Prefixes used: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`.

| Command | Purpose |
| --- | --- |
| `gh repo view --web` | open the repository in the browser |
| `gh issue list` | list peer-testing bug reports filed on Day 8 |
| `gh issue close 3 -c "fixed in abc1234"` | close an issue after fixing it |
| `gh auth status` | confirm the login is still valid |

> **Network note.** GitHub is intermittently unreachable from this network, so Git sends only
> `github.com` traffic through the local proxy on port 7890. If a push fails, check that the proxy
> client is running. To disable: `git config --global --unset http.https://github.com.proxy`

## 13. Known limitations

- Single college, single semester filter at a time; no multi-tenant support.
- Attachments are stored on the local disk — not shared between machines.
- The JWT cannot be revoked before it expires (12 h); logout simply discards it client-side.
- No e-mail or in-app notifications; status changes are visible when the user opens the page.
- The UI is English only by design of this delivery.

## 14. Author

**Joseph Chisha (约瑟夫)** — Taizhou University · Software Project Training, 2026.
