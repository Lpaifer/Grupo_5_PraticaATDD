ALTER TABLE af_jobs ADD COLUMN job_origem_id uuid REFERENCES af_jobs(id);
