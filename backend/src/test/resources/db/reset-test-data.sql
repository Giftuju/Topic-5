-- Executed automatically before every integration test against course_qa_test.
-- Empties all tables (child rows first) and re-inserts the same seed data as database/init.sql.
-- The session time zone is set to UTC so SQL DEFAULT CURRENT_TIMESTAMP values match the
-- application's timestamps (hibernate.jdbc.time_zone=UTC) — no local-time offsets in the tests.
SET time_zone = '+00:00';

DELETE FROM answer_feedback;
DELETE FROM query_result_passages;
DELETE FROM query_history;
DELETE FROM faqs;
DELETE FROM knowledge_chunks;
DELETE FROM course_documents;
DELETE FROM courses;
DELETE FROM course_categories;
DELETE FROM users;

INSERT INTO users (id, username, email, password_hash, full_name, role, active) VALUES
    (1, 'admin',       'admin@campus.edu',       '$2y$10$mPQdljFXW8zy6iMHuN4JxOdIH.JgrwcukPmSEOETG3tBx6QSCOHqW', 'System Administrator', 'ADMIN',      1),
    (2, 'instructor1', 'instructor1@campus.edu', '$2y$10$DPlw2GKj6cTGibrCseY4ZOx5bIE.Tbi8KYjzXVQga0bH8XlgxlgjS', 'Dr. Daniel Okafor',    'INSTRUCTOR', 1),
    (3, 'instructor2', 'instructor2@campus.edu', '$2y$10$DPlw2GKj6cTGibrCseY4ZOx5bIE.Tbi8KYjzXVQga0bH8XlgxlgjS', 'Dr. Grace Adeyemi',    'INSTRUCTOR', 1),
    (4, 'student1',    'student1@campus.edu',    '$2y$10$qxYG1NEN4PJvN55jg5/fve8v0HDXY57zFEE.ePL8RzyiuW6FR9kHC', 'Chidi Okeke',          'STUDENT',    1),
    (5, 'student2',    'student2@campus.edu',    '$2y$10$qxYG1NEN4PJvN55jg5/fve8v0HDXY57zFEE.ePL8RzyiuW6FR9kHC', 'Amaka Eze',            'STUDENT',    1);

INSERT INTO course_categories (id, name, description) VALUES
    (1, 'Computer Science',     'Core computing, systems and database subjects'),
    (2, 'Software Engineering', 'Software processes, testing, architecture and project management'),
    (3, 'Data Science',         'Statistics, data analysis and machine learning foundations');

INSERT INTO courses (id, code, name, description, category_id, instructor_id) VALUES
    (1, 'CS301', 'Database Systems',             'Relational modelling, SQL, normalisation, transactions and indexing', 1, 2),
    (2, 'SE302', 'Software Engineering',         'Requirements, design, testing, version control and agile delivery',   2, 2),
    (3, 'CS305', 'Operating Systems',            'Processes, threads, scheduling, memory management and file systems',  1, 3),
    (4, 'DS310', 'Introduction to Data Science', 'Data preparation, descriptive statistics and introductory machine learning', 3, 3);

INSERT INTO faqs (id, course_id, document_id, question, answer, keywords, priority, active, created_by) VALUES
    (1, 1, NULL, 'What is database normalization?',
        'Database normalization is the process of organising the columns and tables of a relational database to reduce redundant data and prevent update, insertion and deletion anomalies. First normal form (1NF) removes repeating groups, second normal form (2NF) removes partial dependencies on a composite key, third normal form (3NF) removes transitive dependencies, and Boyce-Codd normal form (BCNF) strengthens 3NF for every determinant.',
        'normalisation, 1NF, 2NF, 3NF, BCNF, redundancy, anomalies', 10, 1, 2),
    (2, 1, NULL, 'What is the difference between a primary key and a foreign key?',
        'A primary key uniquely identifies each row in its own table and can never be NULL. A foreign key is a column (or set of columns) in one table that references the primary key of another table; it enforces referential integrity by allowing only values that exist in the referenced table, and it may be NULL.',
        'primary key, foreign key, referential integrity, constraints', 8, 1, 2),
    (3, 2, NULL, 'What is the difference between verification and validation in software testing?',
        'Verification asks "Are we building the product right?" and checks that each development phase satisfies the specification (reviews, inspections, static analysis). Validation asks "Are we building the right product?" and checks that the finished software meets the customer''s actual needs (system testing, acceptance testing, user trials).',
        'verification, validation, V&V, testing, acceptance', 8, 1, 2),
    (4, 3, NULL, 'What is a deadlock in an operating system?',
        'A deadlock is a situation in which two or more processes are each waiting for a resource held by another process in the set, so none of them can proceed. The four Coffman conditions are mutual exclusion, hold and wait, no preemption and circular wait; breaking any one of them prevents deadlock.',
        'deadlock, Coffman conditions, mutual exclusion, circular wait', 8, 1, 3),
    (5, NULL, NULL, 'How do I search the course materials?',
        'Open the Ask / Search page, type a natural-language question or a few keywords, optionally choose a course, and press Search. The system first shows any matching standard FAQ answer, then lists the most relevant passages from processed course documents with document title, section and page citations.',
        'search, ask, help, usage, FAQ', 5, 1, 1);
