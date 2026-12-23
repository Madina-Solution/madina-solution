-- Checkout order idempotency.
-- Existing orders remain valid with NULL idempotency fields. New orders that
-- carry an Idempotency-Key persist only hashed key/scope/request metadata.
ALTER TABLE "orders" ADD COLUMN IF NOT EXISTS "idempotency_key_hash" varchar(64);
ALTER TABLE "orders" ADD COLUMN IF NOT EXISTS "idempotency_scope_hash" varchar(64);
ALTER TABLE "orders" ADD COLUMN IF NOT EXISTS "idempotency_request_hash" varchar(64);
ALTER TABLE "orders" ADD COLUMN IF NOT EXISTS "idempotency_response" jsonb;

CREATE UNIQUE INDEX IF NOT EXISTS "orders_idempotency_key_hash_unique"
  ON "orders" ("idempotency_key_hash");
