-- Import this once if your database was created before January 2027. It keeps all existing data.
-- New installations do not need it, because schema.sql already contains these columns.
-- Written for MariaDB (XAMPP). Importing it a second time does no harm.
USE university_scholarship;

ALTER TABLE staff_users
  ADD COLUMN IF NOT EXISTS username VARCHAR(30) NULL UNIQUE AFTER full_name;

ALTER TABLE contact_messages
  ADD COLUMN IF NOT EXISTS resolved BOOLEAN NOT NULL DEFAULT FALSE AFTER message_body;
