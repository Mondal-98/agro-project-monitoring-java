-- Fail before destructive DDL if any V18 copy needs review.
-- For intentional edits, verify the free text and clear that row's legacy ID before retrying.
CREATE TEMPORARY TABLE project_type_copy_check (
    mismatches BIGINT NOT NULL CHECK (mismatches = 0)
);

INSERT INTO project_type_copy_check (mismatches)
SELECT COUNT(*)
FROM projects p LEFT JOIN project_types t ON t.id = p.project_type_id
WHERE p.project_type_id IS NOT NULL
  AND (t.id IS NULL OR p.project_type IS NULL OR CAST(p.project_type AS BINARY) <> CAST(t.name AS BINARY));

DROP TEMPORARY TABLE project_type_copy_check;
ALTER TABLE projects DROP FOREIGN KEY fk_projects_project_type;
ALTER TABLE projects DROP COLUMN project_type_id;
DROP TABLE project_types;
