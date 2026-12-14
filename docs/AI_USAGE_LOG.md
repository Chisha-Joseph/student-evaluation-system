# AI Usage Log

Required by the course guidelines: a concise record (0.5–1 page) of how AI tools were used
in this project. Update it **as you go**, not at the end.

## 1. Tools used

| Tool | Role in this project | Period |
| --- | --- | --- |
| Doubao (Doubao Work / 豆包办公) | Project scaffolding, dependency setup, Git/GitHub configuration, code generation and review | Day 0 → |
| _e.g. GitHub Copilot / ChatGPT_ | _fill in when used_ | |

## 2. Modules that received AI assistance

| Module | What AI produced | What I verified / changed myself |
| --- | --- | --- |
| Project skeleton (`backend/pom.xml`, `frontend/`) | Directory layout, Maven and npm dependency set | Ran `mvn clean compile` and `npm run build` locally; confirmed versions |
| Environment configuration | `application.yml`, `vite.config.js` proxy, MySQL service setup | Started the backend and checked `/api/health` |
| _(add rows as modules are built)_ | | |

## 3. Bugs or design flaws introduced by AI

Record each concrete problem, so the log is honest and useful:

| # | Symptom | Root cause | Fix |
| --- | --- | --- | --- |
| 1 | _example: backend failed to start, `Access denied for user 'root'`_ | _example: password placeholder in `application.yml` did not match the local MySQL instance_ | _example: set `DB_PASSWORD` env var / corrected the default_ |
| 2 | | | |

## 4. How I verified and fixed it

- Every AI-generated snippet was compiled and executed locally before being committed.
- Database changes were applied to a real MySQL 8.4 instance and checked with `SHOW TABLES` / `SELECT`.
- Each feature was tested against the role matrix (Student / Class Rep / Advisor / Admin) to confirm
  data isolation, not just the happy path.
- Commits were made feature by feature, so each change can be traced and explained during the defense.
