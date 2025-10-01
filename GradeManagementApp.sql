CREATE TABLE grades (
    id SERIAL PRIMARY KEY,
    student_name VARCHAR(100) NOT NULL,
    subject VARCHAR(100) NOT NULL,
    grade INT NOT NULL,
    comments TEXT
);

CREATE USER admin WITH PASSWORD 'admin123';
ALTER USER admin WITH SUPERUSER;
GRANT ALL PRIVILEGES ON DATABASE grade_management TO admin;
GRANT ALL PRIVILEGES ON TABLE grades TO admin;

CREATE USER guest WITH PASSWORD 'guest123';
GRANT CONNECT ON DATABASE grade_management TO guest;
GRANT SELECT ON TABLE grades TO guest;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO guest


INSERT INTO grades (student_name, subject, grade, comments) VALUES
('Иван', 'Математика', 5, 'Отличная работа!'),
('Петр', 'Физика', 4, 'Хорошо, но можно лучше'),
('Мария', 'Химия', 3, 'Нужно больше практики'),
('Алексей', 'Биология', 5, 'Прекрасные результаты'),
('Анна', 'История', 4, 'Очень старалась');

CREATE OR REPLACE FUNCTION fetch_grades(search_value VARCHAR)
RETURNS TABLE(id INTEGER, student_name VARCHAR, subject VARCHAR, grade INTEGER, comments TEXT) AS
$$
BEGIN
    RETURN QUERY 
    SELECT grades.id, grades.student_name, grades.subject, grades.grade, grades.comments
    FROM grades 
    WHERE grades.student_name ILIKE '%' || search_value || '%';
END;
$$ LANGUAGE plpgsql;

GRANT EXECUTE ON FUNCTION fetch_grades(VARCHAR, VARCHAR) TO guest;

CREATE OR REPLACE PROCEDURE insert_grade(
    table_name VARCHAR,
    p_student_name VARCHAR,
    p_subject VARCHAR,
    p_grade INTEGER,
    p_comments TEXT
)
LANGUAGE plpgsql
AS $$
BEGIN
    EXECUTE format(
        'INSERT INTO %I (student_name, subject, grade, comments) VALUES (%L, %L, %s, %L)',
        table_name, p_student_name, p_subject, p_grade, p_comments
    );
END;
$$;

GRANT EXECUTE ON PROCEDURE insert_grade(VARCHAR, VARCHAR, VARCHAR, INTEGER, TEXT) TO admin;

CREATE OR REPLACE PROCEDURE delete_grade(
    table_name VARCHAR,
    student_name_param VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    record_exists BOOLEAN;
BEGIN
    EXECUTE format('SELECT EXISTS (SELECT 1 FROM %I WHERE student_name = $1)', table_name)
    INTO record_exists
    USING student_name_param;

    IF NOT record_exists THEN
        RAISE EXCEPTION 'No records found for student % in table %', student_name_param, table_name;
    END IF;

    EXECUTE format('DELETE FROM %I WHERE student_name = $1', table_name)
    USING student_name_param;
END;
$$;

GRANT EXECUTE ON PROCEDURE delete_grade(VARCHAR, VARCHAR) TO admin;

CREATE OR REPLACE PROCEDURE clear_grades(table_name VARCHAR)
LANGUAGE plpgsql
AS $$
BEGIN

    EXECUTE format('TRUNCATE TABLE %I RESTART IDENTITY', table_name);
END;
$$;

GRANT EXECUTE ON PROCEDURE clear_grades(VARCHAR) TO admin;

CREATE OR REPLACE PROCEDURE create_user(
    IN new_username VARCHAR, 
    IN new_password VARCHAR, 
    IN role_type VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN

    IF role_type NOT IN ('admin', 'guest') THEN
        RAISE EXCEPTION 'Invalid role type. Allowed: admin, guest';
    END IF;

    EXECUTE format('CREATE ROLE %I WITH LOGIN PASSWORD %L', new_username, new_password);

    -- Назначаем права
    IF role_type = 'admin' THEN
        EXECUTE format('ALTER ROLE %I WITH SUPERUSER', new_username);

        EXECUTE format('GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO %I', new_username);

        EXECUTE format('GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO %I', new_username);

        EXECUTE format('GRANT ALL PRIVILEGES ON ALL FUNCTIONS IN SCHEMA public TO %I', new_username);
        EXECUTE format('GRANT ALL PRIVILEGES ON ALL PROCEDURES IN SCHEMA public TO %I', new_username);

        EXECUTE format('GRANT CREATE ON SCHEMA public TO %I', new_username);
   ELSIF role_type = 'guest' THEN
        EXECUTE format('GRANT CONNECT ON DATABASE %I TO %I', current_database(), new_username);

        EXECUTE format('GRANT SELECT ON ALL TABLES IN SCHEMA public TO %I', new_username);

        EXECUTE format('GRANT EXECUTE ON FUNCTION fetch_grades(VARCHAR, VARCHAR) TO %I', new_username);
        EXECUTE format('GRANT EXECUTE ON FUNCTION fetch_list(VARCHAR) TO %I', new_username);
    END IF;
END;
$$;

GRANT EXECUTE ON PROCEDURE create_user(VARCHAR, VARCHAR, VARCHAR) TO admin;

CREATE OR REPLACE PROCEDURE update_grade(
    table_name VARCHAR, 
    p_id INTEGER, 
    p_grade INTEGER, 
    p_comments TEXT
)
LANGUAGE plpgsql
AS $$
DECLARE
    record_exists BOOLEAN;
BEGIN

    EXECUTE format('SELECT EXISTS (SELECT 1 FROM %I WHERE id = $1)', table_name)
    INTO record_exists
    USING p_id;

    IF NOT record_exists THEN
        RAISE EXCEPTION 'Record with ID % does not exist in table %', p_id, table_name;
    END IF;

    EXECUTE format(
        'UPDATE %I SET grade = $1, comments = $2 WHERE id = $3',
        table_name
    ) USING p_grade, p_comments, p_id;
END;
$$;

GRANT EXECUTE ON PROCEDURE update_grade(VARCHAR, INTEGER, INTEGER, TEXT) TO admin;

CREATE PROCEDURE create_table(IN table_name VARCHAR)
LANGUAGE plpgsql
AS $$
BEGIN
    EXECUTE format('CREATE TABLE IF NOT EXISTS %I (
        id SERIAL PRIMARY KEY,
        student_name VARCHAR(255) NOT NULL,
        subject VARCHAR(255) NOT NULL,
        grade INTEGER CHECK (grade BETWEEN 0 AND 100),
        comments TEXT
    )', table_name);
END;
$$;

GRANT EXECUTE ON PROCEDURE create_table(VARCHAR) TO admin;

CREATE PROCEDURE drop_table(IN table_name VARCHAR)
LANGUAGE plpgsql
AS $$
BEGIN
    EXECUTE format('DROP TABLE IF EXISTS %I CASCADE', table_name);
END;
$$;

GRANT EXECUTE ON PROCEDURE drop_table(VARCHAR) TO admin;

CREATE OR REPLACE FUNCTION fetch_list(table_name VARCHAR)
RETURNS TABLE(id INTEGER, student_name VARCHAR, subject VARCHAR, grade INTEGER, comments TEXT) AS $$
BEGIN
    RETURN QUERY 
    EXECUTE format('SELECT id, student_name, subject, grade, comments FROM %I', table_name);
END;
$$ LANGUAGE plpgsql;

GRANT EXECUTE ON FUNCTION fetch_list(VARCHAR) to guest