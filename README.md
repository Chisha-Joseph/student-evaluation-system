# Student Comprehensive Evaluation & Conduct Credit Management System

Final project for **Software Project Training** (10-day individual project).
Topic 6 — Advanced level.

A web system that models the university *comprehensive evaluation* (综合素质测评) and
*conduct credit* workflow: students apply for bonus points, a **class representative**
performs the first-tier review, an **advisor / instructor** confirms the second tier, and
the system computes total scores, class / major rankings and exports Excel reports.

---

## 1. Roles

| Role | Responsibilities |
| --- | --- |
| Student | Submit bonus applications with attachments, track review status, view own score breakdown and ranking |
| Class Representative | First-tier review of applications from **their own class** (approve / reject / return for revision) |
| Advisor / Instructor | Enter or import base scores and deduction records; second-tier review and batch confirmation for assigned classes |
| Administrator | Maintain majors, classes, user accounts and role assignment; configure evaluation categories and scoring rules; global statistics and export |

## 2. Tech Stack

| Layer | Technology |
| --- | --- |
| Frontend | Vue 3 + Vite + Element Plus + Pinia + Vue Router + Axios |
| Backend | Spring Boot 3.5 (Java 17) + Spring Data JPA + Maven |
| Database | MySQL 8.4 (utf8mb4) |
| File storage | Local disk (`./uploads`) for application attachments |
| Excel export | Apache POI / EasyExcel |
| Charts (optional) | ECharts |

## 3. Repository Layout

```
student-evaluation-system/
├── backend/          Spring Boot application (port 8080)
├── frontend/         Vue 3 + Element Plus SPA (port 5173, proxies /api -> 8080)
├── db/
│   └── init.sql      Database initialization script
├── docs/             Requirements, ER diagram, workflow diagrams, test cases, AI usage log
└── README.md
```

## 4. Environment Requirements

| Tool | Version | Check |
| --- | --- | --- |
| JDK | 17 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Node.js | 20+ (LTS) | `node -v` |
| MySQL | 8.0+ | `mysql --version` |

## 5. Setup

### 5.1 Database

```bash
mysql -u root -p < db/init.sql
```

The script drops and recreates the `student_eval` database with `utf8mb4`.

### 5.2 Backend

The database password is **not committed** (this is a public repository). Set it once per machine:

```powershell
setx DB_PASSWORD "your_mysql_root_password"
```

`setx` only affects newly started processes, so close and reopen your terminal (and VS Code)
after running it. Then:

```bash
cd backend
mvn spring-boot:run
```

Alternatively set it for the current shell only:

```powershell
$env:DB_PASSWORD="your_mysql_root_password"
```

Verify: <http://localhost:8080/api/health> → `{"status":"UP","app":"student-eval"}`

### 5.3 Frontend

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies `/api` to `http://localhost:8080`.

## 6. Sample Accounts

Seeded by the data initialization step (added at the MVP milestone):

| Role | Username | Password |
| --- | --- | --- |
| Administrator | `admin` | `admin123` |
| Advisor | `advisor01` | `123456` |
| Class Representative | `rep01` | `123456` |
| Student | `stu001` | `123456` |

## 7. Development Plan (10 days)

| Stage | Days | Deliverable |
| --- | --- | --- |
| Topic selection & setup | 0.5 | Repo, toolchain, scope |
| Feasibility analysis | 0.5 | Tech stack, plan |
| Requirement analysis | 1 | Use-case diagram, feature list, workflows |
| System design | 2 | ER diagram, prototypes, API spec |
| Implementation | 4 | Auth, applications, two-tier review, scoring, ranking, export |
| Software testing | 1 | Functional / permission / state-transition tests |
| Defense preparation | 1 | Report, slides, demo script |

## 8. Daily Git Workflow

The rubric requires continuous multi-day commits, so commit after each working feature:

```powershell
cd "C:\Users\ASUS\Desktop\Joseph\Final Pj AS\student-evaluation-system"
git add -A
git commit -m "feat(review): add class representative first-tier approval"
git push
```

Conventional prefixes used in this repository: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`.

GitHub CLI is already authenticated on this machine, so `git push` works without re-entering
credentials. Useful commands:

| Command | Purpose |
| --- | --- |
| `gh repo view --web` | Open the repository in the browser |
| `gh issue list` | List peer-testing bug reports filed by your classmate on Day 8 |
| `gh issue close 3 -c "fixed in abc1234"` | Close an issue after fixing it on Day 9 |
| `gh auth status` | Confirm the login is still valid |

> **Network note.** GitHub is intermittently unreachable from this network, so Git on this
> machine is configured to send only `github.com` traffic through the local proxy on port 7890.
> If a push fails, check that the proxy client is running. To disable the setting:
> `git config --global --unset http.https://github.com.proxy`

## 9. Author

Joseph (约瑟夫) — Taizhou University
