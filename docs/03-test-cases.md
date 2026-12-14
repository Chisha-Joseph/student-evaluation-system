# Test Cases and Execution Record

**Environment:** Windows 11 · JDK 17.0.21 · Spring Boot 3.5.16 · MySQL 8.4 (port 3306) · Node 26 · Chrome 143
**Build under test:** `main` after the frontend milestone · **Executed:** 2026-12-14
**Test data:** `db/init.sql` (2 majors, 2 classes, 7 students, 6 categories, 6 applications, 1 deduction)

Severity: **H** high (blocks the workflow) · **M** medium · **L** low.
Result column: **PASS** = expected behaviour observed, **FAIL** = deviation found (see note).

## 1. Authentication and access control

| # | Sev | Scenario | Steps | Expected | Result |
| --- | --- | --- | --- | --- | --- |
| TC-01 | H | Valid login | POST `/api/auth/login` with `stu001/123456` | 200, JWT + profile with role STUDENT | PASS |
| TC-02 | H | Wrong password | POST `/api/auth/login` with `stu001/wrong` | 400 `Invalid username or password`, no token | PASS |
| TC-03 | H | Missing token | GET `/api/applications/mine` without header | 401 `Authentication required` | PASS |
| TC-04 | H | Role escalation | Student token on GET `/api/admin/users` | 403 `You do not have permission for this action` | PASS |
| TC-05 | H | Representative sees only own class | `rep01` GET `/api/reviews/first-tier` | Only CS2101 applications (SE2101 item absent) | PASS |
| TC-06 | H | Advisor sees only assigned class | `advisor01` GET `/api/reviews/second-tier` | Only CS2101 items; `advisor02` sees SE2101 only | PASS |
| TC-07 | M | Student cannot read another student | `stu003` GET `/api/applications/2` (owned by stu002) | 403 `You are not allowed to view this application` | PASS |
| TC-08 | M | Change password | POST `/api/auth/change-password` with 3-character new password | 400 `The new password must be at least 6 characters` | PASS |

## 2. Bonus application workflow

| # | Sev | Scenario | Steps | Expected | Result |
| --- | --- | --- | --- | --- | --- |
| TC-09 | H | Upload evidence | POST `/api/files/upload` with `evidence.pdf` | 200 `{url:/uploads/<uuid>.pdf, originalName}` | PASS |
| TC-10 | M | Reject unsupported file | Upload `evidence-test.txt` | 400 `Unsupported file type …` | PASS |
| TC-11 | H | Submit application | STUDENT POST `/api/applications` (category 4, 4 points) | 201/200, status `PENDING_REP`, attachment stored | PASS |
| TC-12 | H | First-tier approve | REP POST `/api/reviews/{id}/first-tier` `{APPROVE}` | Status `REP_APPROVED`, log entry FIRST | PASS |
| TC-13 | H | Return for revision requires a comment | REP POST `{action: RETURN, comment: ""}` | 400 `A comment is required when returning an application` | PASS |
| TC-13b | M | Return with a comment | REP POST `{action: RETURN, comment: "Please upload the attendance sheet"}` | Status `RETURNED`, comment visible to the student | PASS |
| TC-14 | M | Returned item is editable | REP returns item → STUDENT PUT `/resubmit` | Status back to `PENDING_REP`, previous rep decision cleared | PASS |
| TC-15 | H | Second-tier approve with fewer points | ADVISOR POST `{APPROVE, approvedPoints: 2}` on a 2-point request | `ADVISOR_APPROVED`, approvedPoints 2, log SECOND | PASS |
| TC-16 | H | Approved points cannot exceed request | ADVISOR POST `{APPROVE, approvedPoints: 10}` on 2-point request | 400 `Approved points cannot exceed the requested points` | PASS |
| TC-17 | M | Student deletes a pending item | DELETE own `PENDING_REP` application | 204, record gone | PASS |
| TC-18 | M | Student cannot delete an approved item | DELETE own `ADVISOR_APPROVED` application | 400 `An application already under review cannot be deleted` | PASS |
| TC-19 | M | Batch approve | POST `/api/reviews/second-tier/batch` with 2 ids | `{processed: 2}`, both `ADVISOR_APPROVED` | PASS |

## 3. Scores, rankings and exports

| # | Sev | Scenario | Steps | Expected | Result |
| --- | --- | --- | --- | --- | --- |
| TC-20 | H | Base score upsert | POST `/api/scores/base` twice for the same student/semester | One row, latest value wins | PASS |
| TC-21 | H | Total score formula | stu001: base 82.5, bonus 5, deduction 0 | Total 87.5 in ranking and breakdown | PASS |
| TC-22 | H | Deduction lowers the total | stu002: base 88, bonus 2, deduction 3 | Total 87, rank drops below 87.5 | PASS |
| TC-23 | M | Deduction must be positive | POST `/api/scores/deductions` `{points: -2}` | 400 `Deduction points must be greater than zero` | PASS |
| TC-24 | H | Tie handling | Two students with equal totals (85.0 and 85.0) | Both rank 3, next student rank 5 | PASS |
| TC-25 | M | Class ranking scope | `rep01` requests class 2 ranking | 400 `You are not allowed to access this class` | PASS |
| TC-26 | H | Class ranking export | GET `/api/rankings/class/export?classId=1` | 4 047-byte `.xlsx`, 8 columns, title row merged | PASS |
| TC-27 | M | Individual report export | GET `/api/rankings/student/export?studentId=…` | `.xlsx` with identity, 4 numbers, 2 ranks, itemised lists | PASS |
| TC-28 | M | Student cannot export others | `stu003` exports `stu006` | 400 `You can only export your own report` | PASS |

## 4. Organisation maintenance

| # | Sev | Scenario | Steps | Expected | Result |
| --- | --- | --- | --- | --- | --- |
| TC-29 | H | Create account | ADMIN POST `/api/admin/users` (student, class 2) | Account created, major inherited from the class | PASS |
| TC-30 | M | Duplicate username | Create `stu001` again | 400 `This username is already taken` | PASS |
| TC-31 | M | Delete class with students | DELETE `/api/admin/classes/1` | 400 `This class still has 5 student(s), move them first` | PASS |
| TC-32 | M | Delete major with classes | DELETE `/api/admin/majors/1` | 400 `This major still has classes, remove them first` | PASS |
| TC-33 | M | Delete last administrator | DELETE `/api/admin/users/1` when it is the only admin | 400 `The last administrator account cannot be deleted` | PASS |
| TC-34 | L | Category CRUD | Create/edit/deactivate a category | List and student dropdown reflect the flag | PASS |

## 5. UI checks (manual, Chrome)

| # | Sev | Scenario | Expected | Result |
| --- | --- | --- | --- | --- |
| TC-35 | H | Sign-in page | Demo buttons fill credentials, invalid password shows a red toast | PASS |
| TC-36 | H | Role-based navigation | Admin sees 10 menu entries, student sees 3, representative 3 | PASS |
| TC-37 | M | Semester switch | Changing the header semester reloads dashboard counters | PASS |
| TC-38 | M | Second-tier approve dialog | Approve dialog pre-fills requested points, comment saved | PASS |
| TC-39 | M | Application details drawer | Shows fields and the two-tier timeline | PASS |
| TC-40 | L | Narrow window layout | Tables scroll horizontally, no broken layout | PASS |

## 6. Defects found and fixed during testing

| # | Symptom | Root cause | Fix | Status |
| --- | --- | --- | --- | --- |
| D-1 | Login failed with `Could not initialize proxy [Major#1] - no session` | Lazy associations mapped outside the Hibernate session | Enabled `open-in-view` and initialised the security-context user with `@EntityGraph` | Fixed |
| D-2 | `POST /api/scores/base` saved only the first row | A loop with an early `break` left in the controller | Moved the whole batch into `ScoreService.saveBaseScores` | Fixed |
| D-3 | `mvnw` failed to download Maven | Wrapper `distributionUrl` pointed at a non-existent `apache-maven-3-bin.zip` | Corrected to `apache-maven-3.9.16-bin.zip` | Fixed |
| D-4 | `Unknown database 'student_eval'` on first start | Database not created before the first run | Added `db/init.sql`, documented the order in README | Fixed |
| D-5 | Uploading a `.txt` evidence returned a generic 500 | No type validation in the storage service | Added an extension whitelist and a clear 400 message (TC-10) | Fixed |
| D-6 | A representative could return an application with an empty comment (TC-13 failed on first run) | `ReviewService` never validated the comment for the `RETURN` action | Added `requireCommentWhenReturned` to both tiers; re-ran TC-13 and TC-13b | Fixed |
| D-7 | After a resubmission the student still saw the old rejection comment in their list | `resubmit` cleared only `repReviewedAt` | Also clear `repReviewer` and `repComment`, keeping the audit log intact | Fixed |

## 7. Regression notes

- Every fix above was re-tested with the case that exposed it plus the neighbouring cases.
- The complete cycle TC-11 → TC-12 → TC-15 was executed again after D-1/D-2, and the ranking
  numbers were compared against a hand calculation.
- Exports were opened in Excel to confirm column widths, header styling and numeric formats.
