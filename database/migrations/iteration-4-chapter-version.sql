-- Run with the application's database selected. Existing chapters start at revision 1.
SET @chapter_version_ddl = IF(
    EXISTS (SELECT 1 FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'chapter' AND column_name = 'version'),
    'SELECT 1',
    'ALTER TABLE chapter ADD COLUMN version INT NOT NULL DEFAULT 1'
);
PREPARE chapter_version_statement FROM @chapter_version_ddl;
EXECUTE chapter_version_statement;
DEALLOCATE PREPARE chapter_version_statement;
