-- Run against the DevMate schema before starting the updated application.
-- Existing large objects remain available until separately reviewed and cleaned up.
BEGIN;

DO $migration$
DECLARE
    target record;
BEGIN
    FOR target IN
        SELECT columns.table_name, columns.column_name
        FROM information_schema.columns AS columns
        JOIN (VALUES
            ('application', 'content'),
            ('doc', 'parameter'),
            ('doc', 'path'),
            ('doc', 'response_example'),
            ('review', 'content'),
            ('to_do_list', 'content')
        ) AS expected(table_name, column_name) USING (table_name, column_name)
        WHERE columns.table_schema = current_schema()
          AND columns.udt_name = 'oid'
    LOOP
        EXECUTE format(
            'ALTER TABLE %I.%I ALTER COLUMN %I TYPE text USING convert_from(lo_get(%I), ''UTF8'')',
            current_schema(), target.table_name, target.column_name, target.column_name
        );
    END LOOP;
END
$migration$;

COMMIT;
