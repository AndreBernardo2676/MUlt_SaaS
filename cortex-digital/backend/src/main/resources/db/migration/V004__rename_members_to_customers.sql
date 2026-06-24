-- ============================================================================
-- V004 · Rename table `members` → `customers`
-- ============================================================================
-- A entidade Customer substitui semanticamente Member. Postgres atualiza FKs
-- automaticamente. Índices também precisam ser renomeados.
-- ============================================================================

ALTER TABLE members RENAME TO customers;

ALTER INDEX IF EXISTS idx_members_tenant_id    RENAME TO idx_customers_tenant_id;
ALTER INDEX IF EXISTS idx_members_status       RENAME TO idx_customers_status;
ALTER INDEX IF EXISTS idx_members_type         RENAME TO idx_customers_member_type;
