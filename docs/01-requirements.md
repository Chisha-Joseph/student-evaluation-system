# Requirements Specification

**Project:** Student Comprehensive Evaluation & Conduct Credit Management System
**Course:** Software Project Training — Topic 6 (Advanced)
**Author:** Joseph Chisha (约瑟夫) · Taizhou University
**Version:** 1.0 · 2026-12-14

## 1. Purpose

Chinese universities award "comprehensive quality evaluation" (综合素质测评) bonus points for
competitions, volunteering, sports and other activities, and deduct conduct credit for violations.
The process is usually run on paper and spreadsheets: students submit evidence, the class
representative collects it, the advisor verifies it, and the class committee ranks everybody.

This system digitises that process for one semester at a time. It keeps every decision
traceable, calculates the ranking from a single scoring rule, and exports the official Excel
sheets that the college actually uses.

## 2. Stakeholders and roles

| Role | Who | Main goals |
| --- | --- | --- |
| STUDENT | Any enrolled student | Submit bonus applications with evidence, follow their status, see own score and rank, export own report |
| REP | Class representative (班长 / 学委) | Review the applications of **their own class** (first tier): approve, return for revision or reject |
| ADVISOR | Class advisor (辅导员 / 班主任) | Review applications forwarded by representatives (second tier), confirm final points, maintain base scores and deductions |
| ADMIN | College administrator | Maintain majors, classes, accounts and scoring categories, see global statistics |

Two-tier review is mandatory: **no bonus point can be granted by a single person**, and the
second tier may lower but never raise the requested points.

## 3. Scope

### 3.1 In scope

- Account management with four roles and BCrypt-hashed passwords, JWT session.
- Organisation data: majors → classes → students; every class has one advisor and one representative.
- Configurable scoring categories (bonus and deduction), each with default points and weight.
- Bonus application lifecycle with attachments and a review audit trail.
- Base score entry per student per semester, deduction records per student per semester.
- Score calculation: `total = base + approved bonus − deductions`.
- Class ranking and major ranking with tie handling; personal itemised breakdown.
- Excel export: class ranking sheet and individual evaluation report.
- Dashboard statistics for staff roles.
- Data isolation: a representative sees one class, an advisor sees assigned classes, a student
  sees only their own records.

### 3.2 Out of scope

- Multi-college / multi-tenant deployment.
- Scholarship calculation, approval by college leaders, printing.
- Mobile application and offline mode.
- Real-time notifications (e-mail / SMS).

## 4. Functional requirements

### FR-1 Authentication

1. A user signs in with username and password; the response carries a JWT valid for 12 hours.
2. Every subsequent request carries `Authorization: Bearer <token>`.
3. A user can change their own password after confirming the current one; the new password must
   be at least 6 characters.
4. Disabled accounts cannot sign in.

### FR-2 Organisation management (ADMIN)

1. CRUD majors (`code` unique, `name`).
2. CRUD classes (name, grade, major, advisor, representative).
3. A class that still has students cannot be deleted; a major that still has classes cannot be deleted.
4. CRUD accounts: username (unique), password, real name, role, student number, major, class, e-mail.
5. The last remaining administrator cannot be deleted.
6. A student or representative must belong to a class.

### FR-3 Scoring categories (ADMIN)

1. CRUD categories with name, type (`BONUS` / `DEDUCTION`), default points, weight, description, active flag.
2. Inactive categories are hidden from students but kept for historical records.

### FR-4 Bonus application (STUDENT)

1. Create an application: category (bonus only, active), title, description, requested points,
   semester, optional attachment (PDF/image/Word/Excel/ZIP, max 10 MB).
2. The semester is taken from the current global semester filter.
3. List own applications of a semester, filtered by status.
4. A `PENDING_REP` or `RETURNED` application can be deleted by its owner.
5. A `RETURNED` application can be revised and resubmitted; resubmission returns it to `PENDING_REP`
   and clears the representative's previous decision.
6. Everyone involved can read the review history of an application.

### FR-5 Two-tier review (REP / ADVISOR)

1. First tier (REP, own class only): queue of `PENDING_REP` applications; actions `APPROVE`,
   `RETURN` (comment mandatory), `REJECT`.
2. Second tier (ADVISOR, assigned classes): queue of `REP_APPROVED` (and optionally `REP_REJECTED`)
   applications; actions `APPROVE` with confirmed points (may be lower than requested, never
   higher, never negative), or `REJECT`.
3. Batch approve several `REP_APPROVED` applications with their requested points.
4. Every decision writes a `review_log` row with stage, action, comment, reviewer and time.
5. A representative can never decide on another class; an advisor can never decide on a class
   they are not assigned to.

### FR-6 Scores (ADVISOR / ADMIN)

1. Enter or overwrite the base score (0–100) of every student of a class for a semester.
2. Record a deduction (positive points, reason, optional category) for a student.
3. Delete a deduction record.
4. Only students of visible classes can be modified.

### FR-7 Results

1. Class ranking: all students of a class ordered by total score descending; equal totals share the
   same rank, the next rank skips (`1, 2, 2, 4`).
2. Major ranking: same rule across all classes of a major.
3. Personal breakdown: base, bonus, deduction, total, class rank/size, major rank/size, itemised
   bonus and deduction lists.
4. Export the class ranking to `.xlsx` (rank, student no., name, class, base, bonus, deduction, total).
5. Export the individual report to `.xlsx` (identity, four numbers, two ranks, itemised lists).
6. A student may export only their own report.

### FR-8 Dashboard

1. ADMIN: counts of students, advisors, representatives, classes, majors and applications per state.
2. ADVISOR / REP: workflow counts relevant to their scope plus the scoring rule reminder.
3. STUDENT: own four numbers, rank and itemised lists.

## 5. Business rules

| ID | Rule |
| --- | --- |
| BR-1 | `total = baseScore + Σ(approved bonus) − Σ(deductions)`; only `ADVISOR_APPROVED` applications count |
| BR-2 | Approved points fall back to the requested points when the advisor did not change them |
| BR-3 | Bonus requested points must be > 0; deduction points must be > 0 |
| BR-4 | Base score must be between 0 and 100 |
| BR-5 | One base score row per (student, semester); saving again overwrites |
| BR-6 | Only one representative per class; the representative is a member of that class |
| BR-7 | A returned application must carry a comment explaining what to fix |
| BR-8 | The advisor's approved points ≤ the student's requested points |
| BR-9 | Rankings never cross classes for the class ranking, or majors for the major ranking |

## 6. Non-functional requirements

| Area | Requirement |
| --- | --- |
| Security | Stateless JWT (HS256), BCrypt password hashing, method-level authorisation, data isolation enforced in the service layer, DB password supplied through an environment variable |
| Usability | English UI, one navigation entry per task, destructive actions confirmed, inline validation messages |
| Performance | Class ranking of 50 students < 1 s on a laptop; single query per student for bonus/deduction sums |
| Portability | Windows / macOS / Linux; Java 17, Node 18+, MySQL 8 |
| Maintainability | Layered packages (controller → service → repository → entity), DTOs at the boundary, no business logic in controllers |
| Testability | Reproducible database from `db/init.sql`; demo accounts seeded automatically |
| Data integrity | Foreign keys, unique constraints (username, major code, student+semester), transactional writes |

## 7. Acceptance criteria

1. A fresh clone can be running in under 15 minutes following the README.
2. All four roles can log in and see only their own data.
3. A full application cycle (submit → return → resubmit → approve → approve) changes the ranking correctly.
4. Both Excel exports open in Excel with the expected columns and numbers.
5. Deleting a class with students, or a major with classes, is refused with a clear message.
6. The last administrator cannot be deleted.
