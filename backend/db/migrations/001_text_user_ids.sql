-- Changes student and instructor IDs from numbers to text: 4 -> STU004, instructor 100 -> INS001.
-- Quiz, question, assignment and course IDs do not change. No rows are added or deleted.
-- Everything happens in one transaction: if anything fails, nothing changes.
--
-- Back up the database and stop the API first. Run with psql:
--   psql -v ON_ERROR_STOP=1 -U nexora -d nexora < 001_text_user_ids.sql

\set ON_ERROR_STOP on

BEGIN;
SET LOCAL lock_timeout = '10s';

LOCK TABLE students, xp_awards, assessment_quizzes, assessment_assignments,
           assessment_attempts, assessment_submissions IN ACCESS EXCLUSIVE MODE;

-- Safety checks. Stop before changing anything that is not expected.
DO $$
BEGIN
    IF (SELECT count(*) FROM information_schema.columns
        WHERE table_schema = current_schema() AND data_type = 'bigint'
          AND (table_name, column_name) IN (
              ('students', 'id'),
              ('xp_awards', 'student_id'),
              ('assessment_attempts', 'student_id'),
              ('assessment_submissions', 'student_id'),
              ('assessment_quizzes', 'instructor_id'),
              ('assessment_assignments', 'instructor_id'))) <> 6 THEN
        RAISE EXCEPTION 'Stopped: the ID columns are not all numbers. Was this script already run?';
    END IF;

    IF EXISTS (SELECT 1 FROM (
            SELECT id AS n FROM students
            UNION ALL SELECT student_id FROM xp_awards
            UNION ALL SELECT student_id FROM assessment_attempts
            UNION ALL SELECT student_id FROM assessment_submissions) s
        WHERE n < 1 OR n > 999) THEN
        RAISE EXCEPTION 'Stopped: a student number is outside 1-999.';
    END IF;

    IF EXISTS (SELECT 1 FROM (
            SELECT instructor_id AS n FROM assessment_quizzes
            UNION ALL SELECT instructor_id FROM assessment_assignments) i
        WHERE n <> 100) THEN
        RAISE EXCEPTION 'Stopped: found an instructor other than 100. Add a mapping for it first.';
    END IF;
END $$;

ALTER TABLE students
    ALTER COLUMN id TYPE varchar(100) USING 'STU' || lpad(id::text, 3, '0');
ALTER TABLE xp_awards
    ALTER COLUMN student_id TYPE varchar(100) USING 'STU' || lpad(student_id::text, 3, '0');
ALTER TABLE assessment_attempts
    ALTER COLUMN student_id TYPE varchar(100) USING 'STU' || lpad(student_id::text, 3, '0');
ALTER TABLE assessment_submissions
    ALTER COLUMN student_id TYPE varchar(100) USING 'STU' || lpad(student_id::text, 3, '0');

-- The safety check above allows only the demo instructor, 100.
ALTER TABLE assessment_quizzes
    ALTER COLUMN instructor_id TYPE varchar(100) USING 'INS001';
ALTER TABLE assessment_assignments
    ALTER COLUMN instructor_id TYPE varchar(100) USING 'INS001';

COMMIT;
