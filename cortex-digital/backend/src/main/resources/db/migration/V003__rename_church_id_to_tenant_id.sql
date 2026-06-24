-- ============================================================================
-- V003 · Rename column church_id → tenant_id across all business tables
-- ============================================================================
-- Renomeação semântica para refletir a arquitetura SaaS Multi-Tenant.
-- O Postgres mantém constraints FK automaticamente após o RENAME.
-- ============================================================================

ALTER TABLE profiles               RENAME COLUMN church_id TO tenant_id;
ALTER TABLE members                RENAME COLUMN church_id TO tenant_id;
ALTER TABLE financial_categories   RENAME COLUMN church_id TO tenant_id;
ALTER TABLE financial_transactions RENAME COLUMN church_id TO tenant_id;
ALTER TABLE small_groups           RENAME COLUMN church_id TO tenant_id;
ALTER TABLE ministry_departments   RENAME COLUMN church_id TO tenant_id;
ALTER TABLE ministry_schedules     RENAME COLUMN church_id TO tenant_id;
ALTER TABLE events                 RENAME COLUMN church_id TO tenant_id;
ALTER TABLE children_checkins      RENAME COLUMN church_id TO tenant_id;

-- Rename de índices (somente se existirem com o nome legado)
ALTER INDEX IF EXISTS idx_profiles_church_id            RENAME TO idx_profiles_tenant_id;
ALTER INDEX IF EXISTS idx_members_church_id             RENAME TO idx_members_tenant_id;
ALTER INDEX IF EXISTS idx_financial_categories_church_id RENAME TO idx_financial_categories_tenant_id;
ALTER INDEX IF EXISTS idx_financial_transactions_church_id RENAME TO idx_financial_transactions_tenant_id;
ALTER INDEX IF EXISTS idx_ministry_schedules_church_id  RENAME TO idx_ministry_schedules_tenant_id;
ALTER INDEX IF EXISTS idx_events_church_id              RENAME TO idx_events_tenant_id;
ALTER INDEX IF EXISTS idx_children_checkins_church_id   RENAME TO idx_children_checkins_tenant_id;
