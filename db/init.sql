-- =============================================================================
-- Student Comprehensive Evaluation & Conduct Credit Management System
-- Database initialization script  (MySQL 8.0+)
--
-- Usage:  mysql -u root -p < db/init.sql
-- =============================================================================

DROP DATABASE IF EXISTS student_eval;
CREATE DATABASE student_eval
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE student_eval;

-- -----------------------------------------------------------------------------
-- Schema is added milestone by milestone:
--   Day 2 (Design Review) -> full ER model tables
--   Day 5 (MVP)           -> Auth + org + application + review tables
--   Day 6-8 (Change Req.) -> adjustments announced by the instructor
-- -----------------------------------------------------------------------------

SELECT 'student_eval database created' AS init_result;
