-- Message archive support. Additive and safe for existing conversations.
-- Soft-deleted messages remain in storage for audit/retention and are hidden from normal thread queries.
ALTER TABLE "messages" ADD COLUMN IF NOT EXISTS "deleted_at" timestamp;
CREATE INDEX IF NOT EXISTS "messages_deleted_at_idx" ON "messages" ("deleted_at");
