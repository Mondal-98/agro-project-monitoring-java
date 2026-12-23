ALTER TABLE projects ADD COLUMN project_type VARCHAR(150);

-- Preserve the original master reference for historical records, including inactive types.
UPDATE projects
SET project_type = (SELECT t.name FROM project_types t WHERE t.id = projects.project_type_id)
WHERE project_type_id IS NOT NULL;
