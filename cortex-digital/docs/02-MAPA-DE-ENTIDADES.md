# MAPA DE ENTIDADES — Cortex Digital

**Documento 2 de 4 — Fase 1**

---

## 1. Visão Geral · Diagrama ER (texto)

```
                       ┌──────────────┐
                       │   tenants    │  (PK id, slug UNIQUE)
                       │  + business  │
                       │    Type      │  ◀── NEW
                       └──────┬───────┘
                              │ 1
              ┌───────────────┼───────────────┬─────────────────┐
              │ N             │ N             │ N               │ N
       ┌──────▼─────┐   ┌─────▼──────┐  ┌─────▼───────────┐  ┌──▼──────────────┐
       │ profiles   │   │ customers  │  │ financial_      │  │ financial_      │
       │ (users)    │   │  + custom  │  │  categories     │  │  transactions   │
       │            │   │   Data JSON│  │                 │  │                 │
       └────────────┘   └─────┬──────┘  └────────┬────────┘  └──┬──────────────┘
                              │ 1                │ 1            │ N
                              │              ┌───┴────┐         │
                              │              │  has   │         │
                              │              └────────┴─────────┘
                              │ N
                       ┌──────▼─────────────────────────────┐
                       │   LEGACY MODULES (preservados)     │
                       │   ─────────────────────────────     │
                       │   small_groups, small_group_members │
                       │   ministry_departments, ministry_   │
                       │   department_members, ministry_     │
                       │   schedules, events, children_      │
                       │   checkins                          │
                       │   (FK customer_id ex-member_id)     │
                       └─────────────────────────────────────┘
```

---

## 2. Tabela `tenants` (RENOMEADA SEMANTICAMENTE · entidade já existe)

```sql
CREATE TABLE tenants (
    id            UUID PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    slug          VARCHAR(255) NOT NULL UNIQUE,
    logo_url      VARCHAR(500),
    address       VARCHAR(255),
    city          VARCHAR(100),
    state         VARCHAR(50),
    phone         VARCHAR(30),
    email         VARCHAR(255),
    website       VARCHAR(255),
    plan          VARCHAR(30) NOT NULL DEFAULT 'free',
    business_type VARCHAR(30) NOT NULL DEFAULT 'COMMERCIAL',  -- ◀── NEW
    is_active     BOOLEAN NOT NULL DEFAULT true,
    created_at    TIMESTAMP NOT NULL,
    updated_at    TIMESTAMP NOT NULL
);
CREATE INDEX idx_tenants_slug ON tenants(slug);
CREATE INDEX idx_tenants_business_type ON tenants(business_type);
```

**Entidade Java alvo:**
```java
@Entity @Table(name="tenants")
public class Tenant extends BaseEntity {
    private String name;
    private String slug;
    private String logoUrl;
    private String address;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String website;
    private String plan = "free";
    @Enumerated(EnumType.STRING)
    private BusinessType businessType = BusinessType.COMMERCIAL;  // ◀── NEW
    private Boolean isActive = true;
}
```

**Enum `BusinessType` atualizado:**
```java
public enum BusinessType {
    CLINIC,
    WORKSHOP,
    BARBERSHOP,
    BEAUTY_SALON,
    PETSHOP,
    MEDICAL_OFFICE,
    COMMERCIAL  // ◀── NEW (default · pequenos comércios)
}
```

---

## 3. Tabela `profiles` (`UserProfile`) · MUDANÇAS

```sql
-- estado atual
profiles(id, church_id FK→tenants, full_name, email, password, phone, avatar_url, role, is_active, created_at, updated_at)

-- estado alvo
profiles(id, tenant_id FK→tenants, full_name, email, password, phone, avatar_url, role, is_active, created_at, updated_at)
```

**DDL (Flyway):**
```sql
ALTER TABLE profiles RENAME COLUMN church_id TO tenant_id;
ALTER INDEX IF EXISTS idx_profiles_church_id RENAME TO idx_profiles_tenant_id;
```

**Mudança Java:**
```java
@Entity @Table(name="profiles")
public class UserProfile extends BaseEntity {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;   // ◀── era `Tenant church`
    // resto idêntico
}
```

---

## 4. Tabela `customers` (NOVA · ex-`members`)

```sql
-- DDL alvo (após rename)
CREATE TABLE customers (   -- rename de `members`
    id             UUID PRIMARY KEY,
    tenant_id      UUID NOT NULL REFERENCES tenants(id),   -- ex church_id
    full_name      VARCHAR(255) NOT NULL,
    cpf            VARCHAR(20) DEFAULT '',
    phone          VARCHAR(30) DEFAULT '',
    whatsapp       VARCHAR(30) DEFAULT '',
    email          VARCHAR(255) DEFAULT '',
    address        VARCHAR(255) DEFAULT '',
    city           VARCHAR(100) DEFAULT '',
    state          VARCHAR(50) DEFAULT '',
    zip_code       VARCHAR(20) DEFAULT '',
    birth_date     DATE,
    notes          TEXT DEFAULT '',
    photo_url      VARCHAR(500),
    custom_data    JSONB DEFAULT '{}'::jsonb,    -- ◀── NEW

    -- Campos legados de igreja (mantidos para retrocompat dos módulos legacy)
    marital_status VARCHAR(30) DEFAULT 'SINGLE',
    baptism_date   DATE,
    ministry_role  VARCHAR(255) DEFAULT '',
    member_type    VARCHAR(30) NOT NULL DEFAULT 'VISITOR',
    status         VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

    created_at     TIMESTAMP NOT NULL,
    updated_at     TIMESTAMP NOT NULL
);
CREATE INDEX idx_customers_tenant_id ON customers(tenant_id);
CREATE INDEX idx_customers_status ON customers(status);
CREATE INDEX idx_customers_full_name ON customers(full_name);
CREATE INDEX idx_customers_custom_data ON customers USING gin(custom_data);  -- buscas em JSONB
```

**Entidade Java alvo `Customer`** (mesmo arquivo `Member.java` renomeado · campos church-específicos preservados para módulos legacy):

```java
@Entity @Table(name="customers")
public class Customer extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    private String fullName;
    private String cpf = "";
    private String phone = "";
    private String whatsapp = "";
    private String email = "";
    private String address = "";
    private String city = "";
    private String state = "";
    private String zipCode = "";
    private LocalDate birthDate;
    private String notes = "";
    private String photoUrl;

    @Convert(converter = JsonbMapConverter.class)
    @Column(name = "custom_data", columnDefinition = "jsonb")
    private Map<String, Object> customData = new HashMap<>();   // ◀── NEW

    // Campos legados (não removidos · usados por módulos legacy)
    @Enumerated(EnumType.STRING) private MaritalStatus maritalStatus = MaritalStatus.SINGLE;
    private LocalDate baptismDate;
    private String ministryRole = "";
    @Enumerated(EnumType.STRING) private MemberType memberType = MemberType.VISITOR;
    @Enumerated(EnumType.STRING) private MemberStatus status = MemberStatus.ACTIVE;
}
```

### 4.1 Schemas de `customData` por nicho (documentação · sem schema enforcement)

```jsonc
// CLINIC
{
  "procedimento": "Botox",
  "alergias": "Nenhuma",
  "convenio": "Unimed",
  "responsavel": "..."
}

// WORKSHOP
{
  "placa": "ABC1234",
  "modelo": "Gol",
  "ano": 2022,
  "marca": "VW",
  "quilometragem": 85432
}

// BARBERSHOP / BEAUTY_SALON
{
  "tipoCabelo": "ondulado",
  "preferenciaProfissional": "Marcos",
  "alergias": "tintas com amônia"
}

// PETSHOP
{
  "pets": [
    { "nome": "Thor", "especie": "cao", "raca": "Labrador", "idade": 4 },
    { "nome": "Mia",  "especie": "gato", "raca": "Persa",    "idade": 2 }
  ]
}

// MEDICAL_OFFICE
{
  "convenio": "Bradesco Saude",
  "carteirinha": "9988776655",
  "alergias": ["dipirona"],
  "comorbidades": ["hipertensao"]
}

// COMMERCIAL
{
  "razaoSocial": "ACME LTDA",
  "cnpj": "00.000.000/0001-00",
  "limiteCredito": 5000
}
```

> **Decisão:** o backend **não valida** estrutura do JSONB nesta fase. Cada frontend renderiza seu próprio formulário. Validação por schema (JSON Schema) é item da Fase 4.

---

## 5. Tabelas Financeiras · MUDANÇAS

### `financial_categories`
```sql
ALTER TABLE financial_categories RENAME COLUMN church_id TO tenant_id;
```
Java: `FinancialCategory.church` → `FinancialCategory.tenant` (tipo continua `Tenant`).

### `financial_transactions`
```sql
ALTER TABLE financial_transactions RENAME COLUMN church_id TO tenant_id;
-- A FK member_id continua existindo, mas agora referencia `customers` (que é a antiga `members` renomeada).
-- A constraint FK não muda porque a tabela foi renomeada in-place.
```
Java: `FinancialTransaction.church` → `tenant`; `FinancialTransaction.member` → `customer` (tipo `Customer`).

---

## 6. Tabelas Legacy (Church) · MUDANÇAS MÍNIMAS

Todas as tabelas abaixo recebem **somente** o rename de coluna `church_id → tenant_id` (e o nome do campo Java `church → tenant`). Lógica e endpoints preservados.

| Tabela | DDL | Java |
|---|---|---|
| `small_groups` | `RENAME COLUMN church_id TO tenant_id` | `SmallGroup.church → tenant` |
| `small_group_members` | (não tem church_id direto · usa member_id) | `member` → `customer` (tipo `Customer`) |
| `ministry_departments` | `RENAME COLUMN church_id TO tenant_id` | `church → tenant` |
| `ministry_department_members` | (usa member_id) | `member → customer` |
| `ministry_schedules` | `RENAME COLUMN church_id TO tenant_id` | `church → tenant` |
| `events` | `RENAME COLUMN church_id TO tenant_id` | `church → tenant` |
| `children_checkins` | `RENAME COLUMN church_id TO tenant_id` (se aplicável) | `church → tenant` |

> Estas mudanças mantêm a tabela `members` renomeada para `customers` e todas as FKs nas entidades-filho continuam apontando para a mesma tabela (agora `customers`) — Postgres ajusta a constraint automaticamente no `RENAME TABLE`.

---

## 7. Resumo · Cardinalidades

```
Tenant  1 ── N  UserProfile          (um tenant tem vários usuários)
Tenant  1 ── N  Customer             (um tenant tem vários clientes)
Tenant  1 ── N  FinancialCategory
Tenant  1 ── N  FinancialTransaction
Tenant  1 ── N  SmallGroup    (legacy)
Tenant  1 ── N  MinistryDepartment (legacy)
Tenant  1 ── N  Event (legacy)

Customer  1 ── N  FinancialTransaction   (cliente que originou a transação · opcional)
Customer  N ── N  SmallGroup   (via small_group_members · legacy)
Customer  N ── N  MinistryDepartment (via ministry_department_members · legacy)

UserProfile 1 ── N  FinancialTransaction.createdBy  (auditoria de quem criou)
```

---

## 8. Índices Recomendados

Já presentes (a serem renomeados de `..._church_id` → `..._tenant_id`):
- `idx_members_church_id`, `idx_members_status`, `idx_members_type`
- `idx_financial_transactions_church_id`, `idx_financial_transactions_date`

A serem adicionados:
- `idx_customers_custom_data` GIN — buscas em JSONB (`custom_data @> '{"placa":"ABC1234"}'`)
- `idx_tenants_business_type` — filtros de relatórios cross-tenant (admin global)

---

## 9. Enums Existentes Preservados

| Enum | Valores | Mudança |
|---|---|---|
| `UserRole` | ADMIN, PASTOR, TREASURER, SECRETARY, LEADER, RECEPTION, VIEWER | **Nenhuma** (PASTOR continuará disponível para tenants CLINIC do tipo igreja) |
| `MemberType` | VISITOR, CONGREGANT, MEMBER | **Nenhuma** (vive em `customers.member_type` para legacy) |
| `MemberStatus` | ACTIVE, INACTIVE | **Nenhuma** |
| `TransactionType` | INCOME, EXPENSE | **Nenhuma** |
| `PaymentMethod` | CASH, ... | **Nenhuma** |
| `BusinessType` | CLINIC..MEDICAL_OFFICE | **+COMMERCIAL** |

> Não estamos renomeando enums em Fase 1 para evitar quebras em DTOs serializados existentes (`MemberType.getValue()` etc.). Pode ser feito em uma fase de cleanup posterior.

---

## 10. Próximo Documento

**Documento 3:** Estratégia de Migração (sequência Flyway + ordem de PRs + commits sugeridos).
