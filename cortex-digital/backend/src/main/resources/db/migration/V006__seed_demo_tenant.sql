-- ============================================================================
-- V006 · Seed Tenant 'clinica-demo' + Admin 'admin@cortex.com'
-- ============================================================================
-- Idempotente (ON CONFLICT DO NOTHING). Pode ser executado várias vezes.
-- Senha do admin: Cortex@2026!  (BCrypt cost 10)
-- BusinessType: CLINIC
-- ============================================================================

-- Tenant
INSERT INTO tenants (id, name, slug, plan, business_type, is_active, created_at, updated_at)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Clínica Demo Cortex',
    'clinica-demo',
    'pro',
    'CLINIC',
    true,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
)
ON CONFLICT (id) DO NOTHING;

-- Admin user (senha BCrypt de "Cortex@2026!")
INSERT INTO profiles (id, tenant_id, full_name, email, password, role, is_active, created_at, updated_at)
VALUES (
    '00000000-0000-0000-0000-000000000010',
    '00000000-0000-0000-0000-000000000001',
    'Administrador Cortex',
    'admin@cortex.com',
    '$2a$10$c2V5NFe5YSXD0.2XDlUc7.PMFkOQXdtEd60BOZgL2euOVlJ9nP9Rm',
    'ADMIN',
    true,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
)
ON CONFLICT (id) DO NOTHING;

-- Categorias financeiras padrão (4 receitas + 4 despesas relevantes para clínica)
INSERT INTO financial_categories (id, tenant_id, name, type, color, icon, is_active, created_at) VALUES
    ('00000000-0000-0000-0000-000000000101', '00000000-0000-0000-0000-000000000001', 'Consultas',     'INCOME',  '#22c55e', 'stethoscope', true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000102', '00000000-0000-0000-0000-000000000001', 'Procedimentos', 'INCOME',  '#16a34a', 'syringe',     true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000103', '00000000-0000-0000-0000-000000000001', 'Produtos',      'INCOME',  '#15803d', 'shopping-bag',true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000104', '00000000-0000-0000-0000-000000000001', 'Pacotes',       'INCOME',  '#65a30d', 'package',     true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000201', '00000000-0000-0000-0000-000000000001', 'Aluguel',       'EXPENSE', '#ef4444', 'home',        true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000202', '00000000-0000-0000-0000-000000000001', 'Folha',         'EXPENSE', '#ec4899', 'users',       true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000203', '00000000-0000-0000-0000-000000000001', 'Insumos',       'EXPENSE', '#14b8a6', 'box',         true, CURRENT_TIMESTAMP),
    ('00000000-0000-0000-0000-000000000204', '00000000-0000-0000-0000-000000000001', 'Marketing',     'EXPENSE', '#8b5cf6', 'megaphone',   true, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;
