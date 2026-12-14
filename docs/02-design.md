# Design Document

**Project:** Student Comprehensive Evaluation & Conduct Credit Management System
**Version:** 1.0 · 2026-12-14

## 1. Architecture

```
┌────────────────────────────┐      HTTPS/JSON      ┌──────────────────────────────┐
│  Vue 3 SPA (Vite)          │ ───────────────────► │  Spring Boot 3.5 (Java 17)   │
│  Element Plus · Pinia      │  Bearer <JWT>        │  Controller → Service → Repo │
│  vue-router                │ ◄─────────────────── │  Spring Security · JJWT      │
└────────────────────────────┘                      │  Spring Data JPA · POI       │
                                                    └──────────────┬───────────────┘
                                                                   │ JDBC
                                                        ┌──────────▼───────────┐
                                                        │  MySQL 8.4           │
                                                        │  student_eval        │
                                                        └──────────────────────┘
                                                    uploads/ (local attachment storage)
```

- **Stateless REST**: no server session; the JWT carries `sub`, `uid`, `role`, `name`.
- **Single-page frontend** served by Vite in development (`/api` and `/uploads` proxied to 8080);
  `npm run build` produces static files that any web server can host.
- **Layer boundaries**: controllers only translate HTTP ↔ DTO and delegate; all rules live in
  services; repositories are Spring Data interfaces.

### 1.1 Backend package layout

```
com.joseph.studenteval
├── config      SecurityConfig, WebConfig, DataSeeder
├── controller  Auth, Admin, Meta, Application, Review, Score, Ranking, File, Stats
├── dto         AuthDtos, OrgDtos, ApplicationDtos, ScoreDtos
├── entity      User, Major, ClassGroup, EvaluationCategory, BonusApplication,
│               BaseScore, DeductionRecord, ReviewLog, Role, ApplicationStatus
├── exception   BusinessException, GlobalExceptionHandler
├── mapper      DtoMapper
├── repository  8 Spring Data interfaces
├── security    JwtService, JwtAuthFilter
└── service     Auth, Org, Scope, Application, Review, Score, Excel, FileStorage
```

### 1.2 Frontend layout

```
src
├── api/          request.js (axios + interceptors), index.js (typed API groups)
├── stores/       auth.js (JWT + profile), app.js (global semester)
├── router/       role-guarded routes
├── layouts/      MainLayout.vue (sidebar by role, semester selector, user menu)
├── views/        Login, Dashboard, Profile, student/*, review/*, score/*, result/*, admin/*
└── utils/        format.js (status labels, date/point formatting)
```

## 2. Data model

```mermaid
erDiagram
    MAJOR ||--o{ CLASS_GROUP : contains
    CLASS_GROUP ||--o{ SYS_USER : "students of"
    SYS_USER ||--o| CLASS_GROUP : "advisor / representative of"
    SYS_USER ||--o{ BONUS_APPLICATION : submits
    EVALUATION_CATEGORY ||--o{ BONUS_APPLICATION : classifies
    EVALUATION_CATEGORY ||--o{ DEDUCTION_RECORD : classifies
    SYS_USER ||--o{ BASE_SCORE : has
    SYS_USER ||--o{ DEDUCTION_RECORD : receives
    BONUS_APPLICATION ||--o{ REVIEW_LOG : "audited by"
    SYS_USER ||--o{ REVIEW_LOG : writes

    SYS_USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar real_name
        varchar role
        varchar student_no
        bigint major_id FK
        bigint class_id FK
        boolean enabled
    }
    CLASS_GROUP {
        bigint id PK
        varchar name
        varchar grade
        bigint major_id FK
        bigint advisor_id FK
        bigint representative_id FK
    }
    BONUS_APPLICATION {
        bigint id PK
        bigint student_id FK
        bigint category_id FK
        varchar title
        decimal requested_points
        decimal approved_points
        varchar semester
        varchar status
        varchar rep_comment
        varchar advisor_comment
        timestamp created_at
    }
    BASE_SCORE {
        bigint id PK
        bigint student_id FK
        varchar semester
        decimal academic_score
        bigint entered_by FK
    }
    DEDUCTION_RECORD {
        bigint id PK
        bigint student_id FK
        bigint category_id FK
        decimal points
        varchar reason
        varchar semester
    }
    REVIEW_LOG {
        bigint id PK
        bigint application_id FK
        varchar stage
        varchar action
        varchar comment
        bigint reviewer_id FK
        timestamp created_at
    }
```

Design notes:

- `class_group.representative_id` and `class_group.advisor_id` are the **single source of truth for
  data isolation** — no separate membership table is needed.
- `deduction_record.points` is always positive; the sign is applied only in the calculation, so the
  audit list stays readable.
- `base_score` has a unique constraint on `(student_id, semester)` and is upserted.
- `review_log` keeps both tiers with `stage = FIRST | SECOND`, giving a complete history even after
  repeated returns.

## 3. Application state machine

```mermaid
stateDiagram-v2
    [*] --> PENDING_REP : student submits
    PENDING_REP --> REP_APPROVED : rep approves
    PENDING_REP --> REP_REJECTED : rep rejects
    PENDING_REP --> RETURNED : rep returns (comment required)
    RETURNED --> PENDING_REP : student revises & resubmits
    REP_APPROVED --> ADVISOR_APPROVED : advisor approves (points confirmed)
    REP_APPROVED --> ADVISOR_REJECTED : advisor rejects
    REP_REJECTED --> ADVISOR_APPROVED : advisor overrides
    REP_REJECTED --> ADVISOR_REJECTED : advisor confirms rejection
    ADVISOR_APPROVED --> [*]
    ADVISOR_REJECTED --> [*]
```

Only `ADVISOR_APPROVED` contributes points. `RETURNED` is the only state the student can edit.

## 4. Key flows

### 4.1 Submit and approve an application

```mermaid
sequenceDiagram
    actor S as Student
    actor R as Class representative
    actor A as Advisor
    participant API as Spring Boot
    participant DB as MySQL

    S->>API: POST /api/files/upload (evidence)
    API-->>S: /uploads/<uuid>.pdf
    S->>API: POST /api/applications {category, title, points, attachment}
    API->>DB: insert bonus_application (PENDING_REP)
    R->>API: GET /api/reviews/first-tier
    API-->>R: applications of my class only
    R->>API: POST /api/reviews/{id}/first-tier {APPROVE, comment}
    API->>DB: status = REP_APPROVED, insert review_log(FIRST)
    A->>API: POST /api/reviews/{id}/second-tier {APPROVE, approvedPoints}
    API->>DB: status = ADVISOR_APPROVED, insert review_log(SECOND)
    Note over API: ranking recalculates on the next query
```

### 4.2 Score calculation

```
bonus(student, semester)     = Σ coalesce(approved_points, requested_points)
                                over applications with status = ADVISOR_APPROVED
deduction(student, semester) = Σ points over deduction_record (points > 0)
total                        = base_score + bonus − deduction
```

Implemented once in `ScoreService.computeRows(...)`; every ranking, breakdown and Excel export
calls it, so the numbers can never disagree between screens.

Tie handling: rows sorted by total desc; a new total starts a new rank equal to the row index + 1,
otherwise the previous rank is reused (`1, 2, 2, 4`).

### 4.3 Data isolation

| Caller | Visible classes |
| --- | --- |
| ADMIN | all (`class_group` full scan) |
| ADVISOR | `class_group where advisor_id = me` |
| REP | `class_group where representative_id = me` |
| STUDENT | own `class_id` |

`ScopeService.requireClassVisible(user, classId)` throws `IllegalArgumentException` (HTTP 400) before
any read or write; the review queues are filtered by the same visible-class set.

## 5. Security design

1. `POST /api/auth/login` verifies the BCrypt hash and returns a signed JWT (HS256, 12 h).
2. `JwtAuthFilter` validates the token and loads the user with an `@EntityGraph` that initialises
   `classGroup`, `major` and the class's advisor/representative — the security context keeps that
   detached snapshot for the whole request.
3. `SecurityConfig` denies everything except login, health, `/uploads/**` and error pages;
   `@PreAuthorize` adds role checks per controller; the service layer adds scope checks.
4. `401` and `403` return `{"message": "..."}` so the UI can show the reason.
5. CORS is limited to `http://localhost:5173`; the database password comes from `DB_PASSWORD`.

## 6. REST API

| Method | Path | Role | Purpose |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | public | Obtain JWT |
| GET | `/api/auth/me` | any | Current profile |
| POST | `/api/auth/change-password` | any | Change own password |
| GET | `/api/health` | public | Liveness probe |
| GET/POST/PUT/DELETE | `/api/admin/majors[/{id}]` | ADMIN | Majors |
| GET/POST/PUT/DELETE | `/api/admin/classes[/{id}]` | ADMIN | Classes |
| GET/POST/PUT/DELETE | `/api/admin/users[/{id}]` | ADMIN | Accounts (filters: role, classId, keyword) |
| GET/POST/PUT/DELETE | `/api/admin/categories[/{id}]` | ADMIN | Categories |
| GET | `/api/meta/classes`, `/my-classes`, `/majors`, `/categories` | any | Dropdown data |
| GET | `/api/meta/advisors`, `/representatives` | ADMIN | Dropdown data |
| GET | `/api/applications/mine` | STUDENT | Own applications |
| POST | `/api/applications` | STUDENT | Submit |
| PUT | `/api/applications/{id}/resubmit` | STUDENT | Revise a returned item |
| GET | `/api/applications/{id}` | participant | Detail |
| GET | `/api/applications/{id}/logs` | participant | Review history |
| DELETE | `/api/applications/{id}` | owner | Delete pending/returned |
| GET | `/api/reviews/first-tier` | REP/ADMIN | First-tier queue |
| POST | `/api/reviews/{id}/first-tier` | REP/ADMIN | First-tier decision |
| GET | `/api/reviews/second-tier` | ADVISOR/ADMIN | Second-tier queue |
| POST | `/api/reviews/{id}/second-tier` | ADVISOR/ADMIN | Second-tier decision |
| POST | `/api/reviews/second-tier/batch` | ADVISOR/ADMIN | Batch approve |
| GET | `/api/scores/class/{classId}/students` | staff | Students + base/bonus/deduction |
| POST | `/api/scores/base` | ADVISOR/ADMIN | Upsert base scores |
| GET/POST/DELETE | `/api/scores/deductions[/{id}]` | ADVISOR/ADMIN | Deduction records |
| GET | `/api/scores/me` | STUDENT | Own breakdown |
| GET | `/api/scores/student/{id}` | staff | Any breakdown in scope |
| GET | `/api/rankings/class`, `/major` | staff | Rankings |
| GET | `/api/rankings/class/export` | staff | Class ranking `.xlsx` |
| GET | `/api/rankings/student/export` | self/staff | Individual report `.xlsx` |
| GET | `/api/stats/overview` | staff | Dashboard counters |
| POST | `/api/files/upload` | any logged-in | Attachment upload |

## 7. UI map

| Page | Route | Visible to |
| --- | --- | --- |
| Sign in | `/login` | public |
| Dashboard | `/` | all (content by role) |
| My applications | `/applications` | STUDENT |
| My result | `/my-result` | STUDENT |
| First-tier review | `/reviews/first-tier` | REP, ADMIN |
| Second-tier review | `/reviews/second-tier` | ADVISOR, ADMIN |
| Base scores | `/scores/base` | ADVISOR, ADMIN |
| Deduction records | `/scores/deductions` | ADVISOR, ADMIN |
| Class ranking | `/results/class` | REP, ADVISOR, ADMIN |
| Major ranking | `/results/major` | ADVISOR, ADMIN |
| Majors / Classes / Accounts / Categories | `/admin/*` | ADMIN |
| My profile | `/profile` | all |

## 8. Design decisions and trade-offs

| Decision | Why | Cost |
| --- | --- | --- |
| JWT instead of server sessions | SPA-friendly, no shared session store, easy to test with curl | Token revocation is not supported; 12 h expiry limits the risk |
| Class ownership stored on `class_group` | One row answers "who reviews this class", impossible to drift | A representative belongs to exactly one class |
| Single calculation method | Guarantees identical numbers on every screen and in exports | Recomputed on request; acceptable for class/major scale |
| Local file storage (`./uploads`) | Course requirement, no cloud dependency | Not shareable across machines; documented in README |
| `open-in-view: true` | DTO mapping reads lazy associations after the service returns | A small N+1 cost, mitigated by `@EntityGraph` on the security lookup |
| Excel via Apache POI | Full control of header styling and merged title cells | ~10 MB of dependencies |
| English UI only | Requirement of this delivery | Chinese labels would need a locale layer later |
