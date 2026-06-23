# ESTRATÉGIA DE MIGRAÇÃO — Cortex Digital

**Documento 3 de 4 — Fase 1**

---

## 1. Princípio Orientador

Cada **commit** deve manter o projeto **compilando e os testes existentes passando**. Nada de "big bang" — quebramos em 7 PRs sequenciais.

---

## 2. Sequência de PRs (ordem obrigatória)

```
PR-1  Infra & Pacote        ──▶  PR-2  Flyway Baseline    ──▶  PR-3  Tenant + BusinessType
                                                                          │
                                                                          ▼
                              PR-7 Seed & Docker  ◀──  PR-6 Financial  ◀── PR-5 Customer  ◀── PR-4 JWT estendido
```

### PR-1 · Rebrand & Reorganização de Pacotes
**Objetivo:** renomear `com.churchmanager` → `com.cortexdigital` e mover classes para a nova estrutura de pacotes.

**Arquivos:**
- `pom.xml`: groupId `com.cortexdigital`, artifactId `cortex-digital-api`, java.version `21`, dependências Flyway adicionadas.
- `application.yml`: `logging.level.com.cortexdigital`, senha do DB para env var, Flyway habilitado, `ddl-auto: validate`.
- Renomear `ChurchManagerApplication.java` → `CortexDigitalApplication.java`.
- Move-refactor de todas as classes para nova hierarquia (mantendo nomes intactos):
  - `security/*` → `com.cortexdigital.security.*`
  - `config/*` → `com.cortexdigital.config.*`
  - `dto/ApiResponse, PageResponse` + `exception/*` → `com.cortexdigital.shared.*`
  - `entity/Tenant`, `repository/ChurchRepository`(renomeado `TenantRepository`) → `com.cortexdigital.tenant.*`
  - `entity/UserProfile`, `repository/UserProfileRepository`(renomeado `UserRepository`) → `com.cortexdigital.user.*`
  - `entity/Member`(renomeado `Customer`), `MemberRepository`(renomeado `CustomerRepository`) → `com.cortexdigital.customer.*` *(rename Java é feito em PR-5; PR-1 apenas move ainda como `Member`)*
  - Financial → `com.cortexdigital.financial.*`
  - `entity/Event`, `entity/SmallGroup*`, `entity/Ministry*`, `entity/ChildrenCheckin` + respectivos controllers/services/repos → `com.cortexdigital.legacy.church.*`

**Critério de done:** `./mvnw clean compile test` passa em verde.

---

### PR-2 · Flyway Baseline + ddl-auto=validate
**Objetivo:** zero downtime — capturar o schema atual como baseline V001 e impedir Hibernate de alterar o schema.

**Migrations criadas:**
- `V001__baseline.sql` · gerado por dump do schema corrente (apenas DDL · sem dados). Pode ser gerado por `pg_dump --schema-only` em ambiente do usuário, ou reproduzido pela equipe via script de extração de DDL JPA → SQL. **Recomendação:** o usuário roda o backend uma única vez em modo `ddl-auto=create-drop` em DB temporário e o script de baseline é extraído via `pg_dump`. Em DEV o V001 inicia com `CREATE TABLE` puro replicando o estado JPA atual.

**application.yml:**
```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true
    baseline-on-migrate: true
    baseline-version: 0
    locations: classpath:db/migration
```

**Critério de done:** boot da app sobe; `flyway_schema_history` populada; nenhuma migration nova ainda.

---

### PR-3 · Tenant Estendido + BusinessType
**Objetivo:** adicionar `business_type` ao Tenant.

**Migrations:**
- `V002__add_business_type_to_tenants.sql`:
  ```sql
  ALTER TABLE tenants ADD COLUMN business_type VARCHAR(30) NOT NULL DEFAULT 'COMMERCIAL';
  CREATE INDEX idx_tenants_business_type ON tenants(business_type);
  ```

**Código:**
- `BusinessType.java` · adicionar `COMMERCIAL`.
- `Tenant.java` · adicionar campo `businessType`.
- Novo `TenantController` (`/api/tenants/me`, `/api/tenants/me PUT`) + `TenantService` para o usuário ler/atualizar dados do próprio tenant (ADMIN apenas).
- Novos DTOs: `TenantResponseDTO`, `TenantUpdateRequestDTO`.

**Critério de done:** `GET /api/tenants/me` retorna o tenant com `businessType`; `PUT` salva.

---

### PR-4 · JWT estendido com `tenantId` + `businessType`
**Objetivo:** propagar identidade de tenant para o frontend via JWT.

**Código:**
- `CustomUserDetails.java`:
  - novo construtor lê `profile.getTenant().getBusinessType()`.
  - getters `getTenantId()`, `getBusinessType()`.
  - `getChurchId()` marcado `@Deprecated` retorna `getTenantId()`.
- `JwtTokenProvider.generateAccessToken()`:
  - adiciona `.claim("tenantId", userDetails.getTenantId())`.
  - adiciona `.claim("businessType", userDetails.getBusinessType())`.
  - mantém `.claim("churchId", userDetails.getTenantId())` por 1 release (alias deprecated).
- `AuthService.mapToUserResponse()` · novo retorno inclui `tenantId`, `businessType`, `tenantSlug`, `tenantName`, `tenantLogoUrl`.
- `UserResponse.java` (DTO) · adicionar `tenantId`, `businessType`, `tenantSlug`, `tenantLogoUrl`. Mantém `churchId`/`churchName` como aliases deprecated.

**Critério de done:** decodificar JWT (jwt.io) mostra `tenantId` e `businessType`; `/api/auth/me` retorna os mesmos campos; `/api/auth/refresh` também.

---

### PR-5 · Member → Customer · JSONB customData
**Objetivo:** renomear entidade/tabela e introduzir `customData`.

**Migrations:**
- `V003__rename_columns_church_id_to_tenant_id.sql`:
  ```sql
  ALTER TABLE profiles               RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE members                RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE financial_categories   RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE financial_transactions RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE small_groups           RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE ministry_departments   RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE ministry_schedules     RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE events                 RENAME COLUMN church_id TO tenant_id;
  ALTER TABLE children_checkins      RENAME COLUMN church_id TO tenant_id;

  -- rename de índices
  ALTER INDEX IF EXISTS idx_members_church_id              RENAME TO idx_members_tenant_id;
  ALTER INDEX IF EXISTS idx_financial_transactions_church_id RENAME TO idx_financial_transactions_tenant_id;
  ```
- `V004__rename_members_to_customers.sql`:
  ```sql
  ALTER TABLE members RENAME TO customers;
  ALTER INDEX idx_members_tenant_id RENAME TO idx_customers_tenant_id;
  ALTER INDEX idx_members_status    RENAME TO idx_customers_status;
  ALTER INDEX idx_members_type      RENAME TO idx_customers_member_type;
  ```
- `V005__add_custom_data_to_customers.sql`:
  ```sql
  ALTER TABLE customers ADD COLUMN custom_data JSONB NOT NULL DEFAULT '{}'::jsonb;
  CREATE INDEX idx_customers_custom_data ON customers USING gin(custom_data);
  ```

**Código:**
- Rename Java: `Member` → `Customer`, `MemberRepository` → `CustomerRepository`, `MemberService` → `CustomerService`, `MemberController` → `CustomerController`.
- `Customer.java` adiciona `customData` (`@Convert(JsonbMapConverter.class)`).
- Novo `JsonbMapConverter implements AttributeConverter<Map<String,Object>, String>` (usa Jackson · zero dep extra).
- `CustomerController` em `/api/customers` (CRUD completo + filtros + estatísticas + upload de foto).
- DTOs `customer/*`: `CustomerRequestDTO`, `CustomerResponseDTO`, `CustomerListResponseDTO`, `CustomerFilterDTO`, `CustomerStatisticsDTO`, `CustomerStatusUpdateDTO`.
- DTOs aceitam `customData: Map<String,Object>`.
- `MemberController` removido. **Não é criado endpoint alias `/api/members`** (sua aplicação não está em produção ainda · economia de complexidade). Caso queira o alias, basta criar uma classe `LegacyMembersController` que delega a `CustomerController`. *(decisão: aguardar sua confirmação)*
- Entidades legacy (`SmallGroupMember.member`, `MinistryDepartmentMember.member`, `MinistrySchedule.member`, `FinancialTransaction.member`, `ChildrenCheckin.member`) trocam tipo `Member` → `Customer` (campo continua chamado `member` ou pode ser renomeado para `customer` — recomendo manter `member` nas entidades legacy para minimizar surface area). **Decisão: manter campo Java `member` apontando para `Customer` nas entidades legacy.**

**Critério de done:** `mvn test` passa (testes existentes de Member usam classe `Customer` agora via rename); CRUD funciona; queries `WHERE custom_data @> '{...}'` funcionam via JPQL nativo.

---

### PR-6 · Financial · tenant_id + tenant Java
**Objetivo:** trocar `church`/`churchId` por `tenant`/`tenantId` em código financeiro.

**Código:**
- `FinancialCategory.church` → `tenant`
- `FinancialTransaction.church` → `tenant`
- `FinancialTransaction.member` → tipo `Customer` (campo continua `member` ou opcionalmente renomeado para `customer`).
- Repositórios: todos os métodos `findXxxByChurchId` → `findXxxByTenantId`. Os parâmetros JPQL `@Param("churchId")` → `@Param("tenantId")`.
- Services: `getDashboard(UUID churchId)` → `getDashboard(UUID tenantId)`. `userDetails.getChurchId()` → `userDetails.getTenantId()` em todos os controllers.

**Critério de done:** todos os endpoints financeiros respondem 200; testes `FinancialTransactionServiceTest` e `FinancialCategoryServiceTest` em verde.

---

### PR-7 · Seed `clinica-demo` + Dockerfile + Docker Compose
**Objetivo:** ambiente up-and-running com um comando.

**Código:**
- `V006__seed_demo_tenant.sql`:
  ```sql
  INSERT INTO tenants (id, name, slug, plan, business_type, is_active, created_at, updated_at)
  VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Clínica Demo Cortex',
    'clinica-demo',
    'pro',
    'CLINIC',
    true, now(), now()
  );

  -- senha = "admin@123" · BCrypt cost 10
  INSERT INTO profiles (id, tenant_id, full_name, email, password, role, is_active, created_at, updated_at)
  VALUES (
    '00000000-0000-0000-0000-000000000010',
    '00000000-0000-0000-0000-000000000001',
    'Administrador Demo',
    'admin@cortex.com',
    '$2a$10$X9JdJp.kKZl8r9wYf2qWcuM7H1lAKlPjqXvLkqgF3kK0vYqRWvZQO',  -- placeholder · regerar com BCrypt antes do commit
    'ADMIN', true, now(), now()
  );

  -- categorias padrão (replica FinancialCategoryService.createDefaultCategories)
  INSERT INTO financial_categories (id, tenant_id, name, type, color, icon, is_active, created_at) VALUES
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Serviços', 'INCOME',  '#22c55e', 'briefcase', true, now()),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Produtos', 'INCOME',  '#3b82f6', 'shopping-bag', true, now()),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Fornecedores', 'EXPENSE', '#ef4444', 'truck', true, now()),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'Folha', 'EXPENSE', '#f97316', 'users', true, now());
  ```

- `Dockerfile` multi-stage (maven build + runtime jre21-alpine).
- `docker-compose.yml` com serviços `db` (postgres:15) + `app` (build local).
- `README-RUN.md` com instruções de execução local e via Docker.

**Critério de done:**
- `docker compose up` sobe API em `http://localhost:8080`.
- `POST /api/auth/login` com `admin@cortex.com` / `admin@123` retorna 200 + JWT com `tenantId` e `businessType:"CLINIC"`.

---

## 3. Plano de Rollback

Cada migration Flyway tem irmã reversa em `db/migration_undo/U00X__*.sql` (documentação · não executada automaticamente). Em produção, rollback de `RENAME TABLE`/`RENAME COLUMN` é trivial via `RENAME` reverso.

| Migration | Reversa |
|---|---|
| V002 add business_type | `ALTER TABLE tenants DROP COLUMN business_type;` |
| V003 rename church_id | reverter cada `RENAME COLUMN` |
| V004 rename members→customers | `ALTER TABLE customers RENAME TO members;` |
| V005 add custom_data | `ALTER TABLE customers DROP COLUMN custom_data;` |
| V006 seed | `DELETE FROM profiles WHERE id='..0010'; DELETE FROM tenants WHERE id='..0001';` |

---

## 4. Compatibilidade com Testes Existentes

Os testes em `src/test/java/com/churchmanager/service/`:
- `MemberServiceTest` → renomeado para `CustomerServiceTest`, aponta para `CustomerService` (mesmas asserções, mesmas mocks).
- `FinancialTransactionServiceTest`, `FinancialCategoryServiceTest` → ajuste apenas de `getChurchId()` → `getTenantId()` em mocks.
- `EventServiceTest`, `MinistryScheduleServiceTest`, `MinistryDepartmentServiceTest`, `SmallGroupServiceTest`, `DashboardServiceTest`, `ChurchManagerApplicationTests` → renomeados e ajustados aos novos imports.
- H2 em `application-test.yml` · sem JSONB nativo. Solução: `H2 MODE=PostgreSQL` + cast manual OU usar JSON simples (texto) nos testes. Para a Fase 1, **os testes de Customer que exercitam JSONB serão marcados `@Tag("integration")` e rodarão somente com perfil `it` (TestContainers Postgres)**. Testes unitários continuam em H2.

---

## 5. Próximo Documento

**Documento 4:** Lista exaustiva de Arquivos Alterados / Novos / Movidos / Removidos.
