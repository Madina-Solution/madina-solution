-- ============================================================================
-- Madina Solution — Recommended Non-Destructive Indexes & Foreign Keys
-- ============================================================================
-- STATUS: BLUEPRINT ONLY — BELUM DIEKSEKUSI
-- TARGET DATABASE: Neon Project "Madina Solution" (broad-pine-28910752)
--                  Branch "production", DATABASE "Madina Solution" (BUKAN neondb!)
--
-- PRASYARAT WAJIB SEBELUM MENJALANKAN:
--   1. Rekonsiliasi source & schema produksi aktif (~v1.23.2) ke GitHub terlebih dulu.
--   2. Buat snapshot/branch Neon backup sebelum DDL dijalankan.
--   3. Periksa nama kolom aktual jika v1.23.2 menambah/mengubah tabel.
--   4. Jalankan CREATE INDEX CONCURRENTLY DI LUAR blok BEGIN/COMMIT transaction!
--      (Jalankan per statement di psql / Neon SQL editor non-transactional.)
--   5. Untuk constraint UNIQUE dan FOREIGN KEY, cek data duplikat/orphan terlebih dulu
--      menggunakan query verifikasi yang disediakan di bagian bawah file ini.
--
-- Schema sumber verifikasi: src/db/schema.ts (commit dc59184, 709 baris).
-- ============================================================================

-- ----------------------------------------------------------------------------
-- BAGIAN A: QUERY CEK DATA ORPHAN / DUPLIKAT SEBELUM CONSTRAINT (READ-ONLY)
-- ----------------------------------------------------------------------------
-- SELECT user_id, product_id, COUNT(*) FROM favorites WHERE product_id IS NOT NULL GROUP BY 1, 2 HAVING COUNT(*) > 1;
-- SELECT user_id, service_id, COUNT(*) FROM favorites WHERE service_id IS NOT NULL GROUP BY 1, 2 HAVING COUNT(*) > 1;
-- SELECT o.id, o.coupon_id FROM orders o LEFT JOIN coupons c ON c.id = o.coupon_id WHERE o.coupon_id IS NOT NULL AND c.id IS NULL;
-- SELECT c.id, c.parent_id FROM categories c LEFT JOIN categories p ON p.id = c.parent_id WHERE c.parent_id IS NOT NULL AND p.id IS NULL;

-- ----------------------------------------------------------------------------
-- BAGIAN B: INDEXES (NON-DESTRUKTIF, ZERO TABLE WRITE LOCK DENGAN CONCURRENTLY)
-- ----------------------------------------------------------------------------

-- Catalog (Products & Services)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_products_category_active
  ON products (category_id, is_active);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_products_featured_active
  ON products (is_featured, is_active);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_product_pricing_tiers_product_active
  ON product_pricing_tiers (product_id, is_active, min_quantity);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_services_category_active
  ON services (category_id, is_active);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_services_featured_active
  ON services (is_featured, is_active);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_categories_parent_id
  ON categories (parent_id) WHERE parent_id IS NOT NULL;

-- Orders & Order Workflow
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_user_created_desc
  ON orders (user_id, created_at DESC) WHERE user_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_status_created_desc
  ON orders (status, created_at DESC);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_assigned_designer
  ON orders (assigned_designer) WHERE assigned_designer IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_assigned_production
  ON orders (assigned_production) WHERE assigned_production IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_coupon_id
  ON orders (coupon_id) WHERE coupon_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_order_items_order_id
  ON order_items (order_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_order_items_product_id
  ON order_items (product_id) WHERE product_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_order_items_service_id
  ON order_items (service_id) WHERE service_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_order_status_history_order_created_desc
  ON order_status_history (order_id, created_at DESC);

-- Payments & Finance
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_order_created_desc
  ON payments (order_id, created_at DESC);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_provider_payment_id
  ON payments (provider_payment_id) WHERE provider_payment_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payments_status
  ON payments (status);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_payment_events_payment_id
  ON payment_events (payment_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_finance_transactions_order_id
  ON finance_transactions (order_id) WHERE order_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_finance_transactions_payment_id
  ON finance_transactions (payment_id) WHERE payment_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_finance_transactions_date_desc
  ON finance_transactions (transaction_date DESC);

-- Reviews, Favorites, Addresses
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_reviews_product_approved_created_desc
  ON reviews (product_id, is_approved, created_at DESC) WHERE product_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_reviews_service_approved_created_desc
  ON reviews (service_id, is_approved, created_at DESC) WHERE service_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_reviews_user_id
  ON reviews (user_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_addresses_user_id
  ON addresses (user_id);

-- Partial UNIQUE indexes on favorites (jalankan SETELAH memastikan 0 duplikat via Bagian A)
CREATE UNIQUE INDEX CONCURRENTLY IF NOT EXISTS uq_favorites_user_product
  ON favorites (user_id, product_id) WHERE product_id IS NOT NULL;

CREATE UNIQUE INDEX CONCURRENTLY IF NOT EXISTS uq_favorites_user_service
  ON favorites (user_id, service_id) WHERE service_id IS NOT NULL;

-- Design Revisions, Notifications, Messages
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_design_revisions_order_id
  ON design_revisions (order_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_design_revisions_designer_id
  ON design_revisions (designer_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_notifications_user_unread_created_desc
  ON notifications (user_id, read_at, created_at DESC) WHERE user_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_messages_order_created
  ON messages (order_id, created_at) WHERE order_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_messages_sender_id
  ON messages (sender_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_messages_receiver_id
  ON messages (receiver_id);

-- Content, Audit Logs & Media
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_articles_published_date_desc
  ON articles (is_published, published_at DESC);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_articles_category_published
  ON articles (category, is_published) WHERE category IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_articles_author_id
  ON articles (author_id) WHERE author_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_logs_created_desc
  ON audit_logs (created_at DESC);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_logs_user_id
  ON audit_logs (user_id) WHERE user_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_audit_logs_resource_id
  ON audit_logs (resource, resource_id) WHERE resource_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_media_order_id
  ON media (order_id) WHERE order_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_media_user_purpose
  ON media (user_id, purpose) WHERE user_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_media_revision_id
  ON media (revision_id) WHERE revision_id IS NOT NULL;

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_password_reset_tokens_user_id
  ON password_reset_tokens (user_id);

-- ----------------------------------------------------------------------------
-- BAGIAN C: FOREIGN KEYS (OPSIONAL — HANYA SETELAH CEK ORPHAN DI BAGIAN A = 0)
-- ----------------------------------------------------------------------------
-- ALTER TABLE orders
--   ADD CONSTRAINT fk_orders_coupon_id
--   FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE SET NULL NOT VALID;
-- ALTER TABLE orders VALIDATE CONSTRAINT fk_orders_coupon_id;
--
-- ALTER TABLE categories
--   ADD CONSTRAINT fk_categories_parent_id
--   FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE SET NULL NOT VALID;
-- ALTER TABLE categories VALIDATE CONSTRAINT fk_categories_parent_id;
