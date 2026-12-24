ALTER TABLE projects ADD COLUMN is_template BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE pitch_templates (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    project_id BIGINT,
    problem_statement TEXT,
    solution TEXT,
    rabbit_holes TEXT,
    risks TEXT,
    no_gos TEXT,
    appetite_days INTEGER,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_pitch_templates_projects FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_pitch_templates_project_id ON pitch_templates (project_id);

INSERT INTO pitch_templates (name, problem_statement, solution, rabbit_holes, no_gos, appetite_days) VALUES
('New feature',
 '**Who** has the problem, and **what** can they not do today?

Describe one concrete situation where it hurts.',
 'Sketch the core flow in a few steps. Stay rough: leave room for the team to design the details.',
 '- Which part could take far longer than it looks?',
 '- What are we deliberately not building this time?',
 30),
('Improvement to something existing',
 '**What** works badly today, and how do you know?',
 'The smallest change that removes most of the pain.',
 '- What else depends on the part being changed?',
 '- No redesign beyond the pain described above.',
 10);
