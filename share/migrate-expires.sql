-- one-off for the live database made before lists expired (schema.sql has it for new ones):
-- npx wrangler d1 execute spotifry-lists --remote --file=migrate-expires.sql
ALTER TABLE lists ADD COLUMN expires INTEGER NOT NULL DEFAULT 0;
UPDATE lists SET expires = created + 365 * 24 * 60 * 60 * 1000;
CREATE INDEX IF NOT EXISTS lists_expires ON lists (expires);
