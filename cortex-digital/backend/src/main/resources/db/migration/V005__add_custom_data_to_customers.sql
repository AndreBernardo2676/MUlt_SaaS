-- ============================================================================
-- V005 · Add custom_data JSONB to customers
-- ============================================================================
-- Atributos dinâmicos específicos por nicho de negócio (BusinessType).
-- Exemplos:
--   CLINIC:   { "procedimento": "Botox", "alergias": "Nenhuma" }
--   WORKSHOP: { "placa": "ABC1234", "modelo": "Gol", "ano": 2022 }
--   PETSHOP:  { "pets": [{"nome":"Thor","raca":"Labrador"}] }
-- ============================================================================

ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS custom_data JSONB NOT NULL DEFAULT '{}'::jsonb;

CREATE INDEX IF NOT EXISTS idx_customers_custom_data
    ON customers USING gin(custom_data);
