-- ============================================================================
-- V002 · Add business_type to tenants
-- ============================================================================
-- Multi-niche SaaS support: each tenant is now anchored to a business segment.
-- Default 'COMMERCIAL' ensures backward compatibility for existing rows.
-- ============================================================================

ALTER TABLE tenants
    ADD COLUMN IF NOT EXISTS business_type VARCHAR(30) NOT NULL DEFAULT 'COMMERCIAL';

CREATE INDEX IF NOT EXISTS idx_tenants_business_type ON tenants(business_type);
