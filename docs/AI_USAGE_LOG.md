# AI Usage Log

Course requirement: 0.5–1 page describing how AI was used, which modules it produced, **which
bugs AI introduced and how they were fixed**, and how the result was verified.

## 1. Tools used

| Tool | Role in this project | Period |
| --- | --- | --- |
| Doubao (豆包办公 / Doubao Work) | Environment setup, GitHub configuration, code generation, documentation drafting, test execution support | Day 0 – Day 10 |
| Spring Boot / Vue official documentation | Reference for configuration and API details | as needed |

## 2. What AI produced, and what I verified myself

| Module | Produced by AI | My verification / change |
| --- | --- | --- |
| Toolchain and environment | Install commands for JDK 17, Maven, Node, MySQL 8.4, VS Code extensions, PATH and `JAVA_HOME` setup | Ran every command myself, checked versions, fixed the MySQL service registration manually |
| GitHub setup | `gh` authentication flow, remote configuration, `.gitignore`, `.gitattributes`, commit workflow | Authorised the device code in my own browser, confirmed with `gh auth status` and `git push` |
| Database schema | 8 entities, relationships, unique constraints, seed data in `DataSeeder` | Read every entity, checked the generated DDL with `SHOW CREATE TABLE`, compared it with my ER diagram |
| Security layer | `JwtService`, `JwtAuthFilter`, `SecurityConfig`, `@PreAuthorize` rules | Tested 401/403 paths and every role with curl (TC-01 … TC-08) |
| Business services | Application, review, scoring, Excel, file storage services | Recalculated rankings by hand for the seeded data and compared with the API output |
| REST controllers | 9 controllers, DTO records, global exception handler | Called every endpoint with PowerShell/curl, including negative cases |
| Vue frontend | 16 pages, router guards, Pinia stores, axios layer | Clicked through all four roles in Chrome, checked the console for errors |
| Documentation | Requirement, design, test-case and README drafts | Rewrote wording, corrected numbers, added the real defect list |

## 3. Bugs introduced by AI and how they were fixed

| # | Symptom | Why the AI code was wrong | Fix |
| --- | --- | --- | --- |
| 1 | `mvnw` failed: "Could not find or load … apache-maven-3-bin.zip" | The generated wrapper pointed at a version-less file name that does not exist on the mirror | Corrected `distributionUrl` to `apache-maven-3.9.16-bin.zip` and re-ran `mvn -version` |
| 2 | Backend start-up failed: `Unknown database 'student_eval'` | The AI generated `application.yml` before any script created the schema, and `ddl-auto: update` cannot create a database | Added `db/init.sql` (database creation first), documented the order in the README |
| 3 | `MySQLDialect does not need to be specified` warning and a failing start-up | Deprecated explicit dialect property left in the YAML | Removed the property; Hibernate detects the dialect |
| 4 | Database password committed to a public repository | The AI wrote the literal password into `application.yml` | Replaced with `${DB_PASSWORD}`, stored the value in a user environment variable, rewrote the Git history hint in the README |
| 5 | Login returned `Could not initialize proxy [Major#1] - no session` | Generated entities used `FetchType.LAZY` but the DTO mapper read `user.getMajor().getName()` after the transaction closed | Enabled `spring.jpa.open-in-view` and made the security filter load the user with an `@EntityGraph` covering `classGroup`, `major` and the class's advisor/representative |
| 6 | `POST /api/scores/base` saved only the first student | The generated controller contained a loop with an early `break` that looked like a validation step | Moved the batch into `ScoreService.saveBaseScores`, which also performs the scope check (TC-20) |
| 7 | Representative could return an application with an empty comment | `ReviewService` validated the action but not the comment | Added `requireCommentWhenReturned` for both tiers (TC-13) |
| 8 | After resubmission the student still saw the old rejection text | `resubmit` cleared the timestamp but not the comment/reviewer | Clear `repComment`, `repReviewer`, `repReviewedAt`; the historical decision stays in `review_log` (TC-14) |
| 9 | Uploading a `.txt` file produced a generic 500 | No type validation in `FileStorageService` | Extension whitelist and a clear 400 message (TC-10) |

## 4. How I checked the AI output

- Every generated class was compiled (`mvn clean compile`) and every endpoint executed before commit.
- The scoring rule was verified twice: once from the API response and once by hand
  (`82.5 + 5 − 0 = 87.5`, rank 2 of 5), including a tie case (`85` twice → ranks 3 and 3, next 5).
- Role isolation was tested with four accounts, always checking that the *other* class data is absent,
  not only that the happy path works.
- Excel exports were opened in Excel to confirm headers, merged title row and number formats.
- The UI was clicked through in Chrome for all four roles; console and network errors were inspected.
- Anything the AI claimed but I could not reproduce was removed from the code and from the documents.

## 5. Reflection

The AI was fastest at boilerplate: entities, DTOs, CRUD controllers, the axios layer and the
Element Plus tables. It was weakest exactly where the course warns: **transaction boundaries,
lazy loading and validation rules** — bugs 5, 7 and 8 all came from "looks correct" code that
only fails at runtime. Reading the generated code line by line, then testing the negative path
(wrong role, empty comment, duplicate username), found every one of them. I would not ship
AI-generated persistence code again without running the negative test cases first.
