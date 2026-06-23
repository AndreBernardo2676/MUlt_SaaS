# RELATÓRIO ARQUITETURAL — Cortex Digital

**Documento 1 de 4 — Fase 1 (Backend Multi-Tenant)**
**Data:** 2026-01
**Stack alvo:** Java 21 · Spring Boot 3.3.x · PostgreSQL 15+ · Flyway · Docker

---

## 1. Diagnóstico do Estado Atual

O backend recebido é um SaaS de gerenciamento de igrejas (`church-manager-api`, pacote `com.churchmanager`) razoavelmente bem estruturado, **já parcialmente preparado para multi-tenant**:

### 1.1 Pontos fortes que serão preservados integralmente
| Componente | Estado | Ação |
|---|---|---|
| `SecurityConfig` | OK · Stateless · JWT filter na cadeia | Manter, apenas liberar `/api/auth/refresh` (já liberado) |
| `JwtAuthenticationFilter` | OK · `OncePerRequestFilter` | Manter sem alteração |
| `JwtTokenProvider` | Funcional · gera access+refresh · claim `churchId` | **Estender** com `tenantId` e `businessType` |
| `CustomUserDetails` | Expõe `id`, `email`, `role`, `churchId` | **Estender** com `tenantId` e `businessType` |
| `CustomUserDetailsService` | OK · `loadByEmail`/`loadById` | Manter sem alteração |
| `JwtAuthenticationEntryPoint` | OK | Manter sem alteração |
| `BaseEntity` (UUID + timestamps) | OK | Manter sem alteração |
| `GlobalExceptionHandler` | OK · ProblemDetail-style | Manter, adicionar exceções de tenant |
| `ApiResponse<T>` envelope | OK | Manter |
| `PageResponse<T>` | OK | Manter |
| Módulo Financeiro (Category/Transaction/Report) | **100% reaproveitável** | Apenas trocar referência `church` → `tenant` |
| Swagger/OpenAPI | OK | Manter |
| Lombok + Builder pattern | OK | Manter |
| JPA + Hibernate UUID | OK | Manter |

### 1.2 Descobertas estratégicas importantes
1. **A entidade `Tenant` já existe** (`entity/Tenant.java`), mapeada para a tabela `tenants`. Possui `name`, `slug`, `logoUrl`, `address`, `city`, `state`, `phone`, `email`, `website`, `plan`, `isActive`. **Falta apenas `businessType`**.
2. **O enum `BusinessType` já existe** com 6 valores (CLINIC, WORKSHOP, BARBERSHOP, BEAUTY_SALON, PETSHOP, MEDICAL_OFFICE). **Falta `COMMERCIAL`**.
3. **`UserProfile.church` aponta para `Tenant`** (a tabela é `tenants`, mas a coluna FK é `church_id`). A semântica já é Tenant, apenas o nome do campo Java e da coluna FK ainda é "church".
4. **`FinancialCategory` e `FinancialTransaction` também referenciam `Tenant`** via campo `church` e coluna `church_id`.
5. **DTO `RefreshTokenRequest` e endpoint `/api/auth/refresh` já estão implementados** (`AuthController.refresh` + `AuthService.refreshToken`). **Falta apenas atualizar as claims do token.**
6. **Não há Flyway configurado.** O projeto usa `spring.jpa.hibernate.ddl-auto=update`. Vamos introduzir Flyway desde a Fase 1.
7. **A senha do banco está hardcoded** em `application.yml` (`Aca271126@#`). Será movida para variável de ambiente.
8. **Não há `CustomerRepository`/`CustomerService`.** Existe apenas `Member` (church-domain). Decisão arquitetural detalhada na seção 3.
9. **Módulos church-específicos existentes** (preservados conforme requisito #2 — "Não remover funcionalidades existentes"):
   - `Event`, `EventController`, `EventService`, `EventRepository`
   - `SmallGroup`, `SmallGroupMember` (+ controller/service/repository)
   - `MinistryDepartment`, `MinistryDepartmentMember`, `MinistrySchedule` (+ controller/service/repository)
   - `ChildrenCheckin`
   - Estes serão **mantidos sem alteração de comportamento**, apenas com a FK `church_id` renomeada para `tenant_id` (vide estratégia na seção 4.3).

---

## 2. Visão Arquitetural Alvo — Cortex Digital

```
┌──────────────────────────────────────────────────────────────────┐
│                     CORTEX DIGITAL — SaaS                        │
│             Multi-Tenant · Multi-Nicho · Single-DB               │
└──────────────────────────────────────────────────────────────────┘

  ┌────────────────┐        ┌─────────────────────────────────┐
  │  React + Vite  │◀──────▶│  Spring Boot 3.3 / Java 21     │
  │  (frontend)    │  REST  │  com.cortexdigital.*           │
  └────────────────┘  JWT   └─────────────────────────────────┘
                                          │
                                          ▼
                            ┌─────────────────────────────┐
                            │  PostgreSQL 15+             │
                            │  Schema único · Tenant FK   │
                            │  Flyway versionado          │
                            └─────────────────────────────┘
```

### 2.1 Estratégia de Tenancy
**Modelo escolhido: Discriminator Column (shared schema, shared database)**

- Todas as tabelas de negócio possuem coluna `tenant_id UUID NOT NULL`.
- Toda query passa por `tenantId` extraído do JWT (via `CustomUserDetails.getTenantId()`).
- Repositórios usam `findXxxByTenantId(...)` (padrão atual do projeto com `churchId` apenas renomeado).
- Não há schemas separados nem múltiplas conexões.
- **Justificativa:** simplicidade operacional para VPS Linux + Postgres, sem perder isolamento.

### 2.2 Estratégia de Identidade de Negócio (BusinessType)
**Modelo escolhido: Tenant.businessType + customData JSONB**

- O tipo de negócio é fixado **no Tenant** (não no usuário), pois um SaaS típico tem 1 tenant = 1 segmento.
- O JWT carrega `businessType` (claim do token) para o frontend renderizar UI sem chamada extra.
- A entidade `Customer` recebe um campo `customData JSONB` para acomodar atributos específicos por nicho **sem migrations a cada novo segmento**.
- Quando a maturidade de um nicho exigir, entidades especializadas (`Vehicle`, `Pet`, `Appointment`) podem ser criadas em **fases futuras** (Fase 3).

### 2.3 Estrutura de Pacotes Alvo
Conforme requisito #11, reorganizar para domínio de negócio (não por camada):

```
com.cortexdigital
├── CortexDigitalApplication.java
├── config            (Security, Cors, Web, OpenApi)
├── security          (JwtTokenProvider, JwtAuthenticationFilter, CustomUserDetails, CustomUserDetailsService, JwtAuthenticationEntryPoint)
├── shared            (BaseEntity, ApiResponse, PageResponse, GlobalExceptionHandler, exceptions comuns)
├── auth              (AuthController, AuthService, dto/, exceptions)
├── tenant            (Tenant entity, TenantRepository, TenantController, TenantService, dto/)
├── user              (UserProfile, UserRepository, UserController, UserService, dto/)
├── customer          (Customer entity, CustomerRepository, CustomerController, CustomerService, dto/)
├── financial         (FinancialCategory, FinancialTransaction, controllers, services, repositories, dto/, FinancialReportService)
├── reports           (futuro · placeholder)
├── automation        (futuro · placeholder)
├── whatsapp          (futuro · placeholder)
├── subscription      (futuro · placeholder)
└── legacy.church     (Event, SmallGroup*, Ministry*, ChildrenCheckin — preservados intactos sob este sub-pacote para evitar quebra)
```

**Decisão crítica — pacote `legacy.church`:**
Como o requisito #12 exige "não quebrar o projeto" e "preservar funcionalidades existentes", mas os módulos de Event/SmallGroup/Ministry só fazem sentido para igrejas, eles serão movidos para `com.cortexdigital.legacy.church`. Permanecem 100% funcionais (rotas `/api/events`, `/api/small-groups`, `/api/ministries`) **mas só serão expostos no frontend quando `businessType=CLINIC` ou um novo `CHURCH` for adicionado**. Esta isolação preserva sua opção de reativá-los sem dívida técnica.

---

## 3. Decisão sobre Member → Customer

A diretriz #5 manda "transformar Member em Customer". Há 3 abordagens possíveis. Recomendo a **Abordagem B**:

| | A · Rename in-place | **B · Rename + alias (recomendada)** | C · Coexistência |
|---|---|---|---|
| Tabela | `members` → `customers` | `members` → `customers` | `members` + `customers` |
| Classe Java | `Member` → `Customer` | `Member` → `Customer` | ambas |
| Refs em SmallGroupMember, FinancialTransaction.member, MinistryDepartmentMember, ChildrenCheckin, MinistrySchedule | Atualizadas | **Atualizadas para `Customer`** | Apontam pra Member legado |
| customData JSONB | Adicionado | **Adicionado** | Apenas em Customer |
| Endpoints | `/api/customers` substitui `/api/members` | **`/api/customers` (novo) + alias 410 em `/api/members` documentado** | Ambos endpoints |
| Compilação | OK | **OK** | OK |
| Risco | Alto | **Médio** | Baixo (mas com débito) |
| Reaproveitamento | Total | **Total** | Parcial |

**Justificativa da Abordagem B:**
- Rename físico via Flyway `ALTER TABLE members RENAME TO customers` mantém todos os dados.
- A entidade `Customer extends BaseEntity` recebe `tenant` + `customData JSONB` + todos os campos atuais de `Member`.
- Entidades legadas (`SmallGroupMember.member`, `FinancialTransaction.member`, etc.) passam a referenciar `Customer` (mesma tabela, só renomeada). Compilação preservada com `import alias`.
- Endpoint legado `/api/members/**` continua existindo como **fachada deprecated** (redirect 308 ou wrapper que delega para CustomerController), garantindo zero quebra em integrações externas hipotéticas.

---

## 4. Decisão sobre Coluna `church_id` no Banco

| | A · Renomear coluna | B · Manter coluna, renomear só Java |
|---|---|---|
| DDL | `ALTER TABLE x RENAME COLUMN church_id TO tenant_id` | nenhum |
| Queries JPQL existentes (`m.church.id`) | atualizar para `m.tenant.id` | apenas Java muda; tabela continua `church_id` |
| Queries nativas (se houver) | atualizar | nada |
| Limpeza semântica | **Total** | parcial (zumbi) |
| Recomendação | **SIM — renomear** | descartada |

**Recomendação:** renomear via Flyway com `RENAME COLUMN`. É reversível, atômico e elimina dívida semântica permanentemente.

---

## 5. Decisão sobre Flyway

Ainda **não há Flyway** no projeto. A Fase 1 introduzirá:

- Dependência `org.flywaydb:flyway-core` e `flyway-database-postgresql` no `pom.xml`.
- `spring.jpa.hibernate.ddl-auto=validate` (não mais `update`) — garante que JPA jamais altera o schema em produção.
- `spring.flyway.enabled=true` + `spring.flyway.baseline-on-migrate=true` + `baseline-version=0`.
- Estrutura: `src/main/resources/db/migration/V001__baseline.sql` ... `V010__add_customer_jsonb.sql` (detalhado no Documento 3 — Plano de Migração).

---

## 6. Decisão sobre Renomeação de Pacote (`com.churchmanager` → `com.cortexdigital`)

**Recomendação: SIM, renomear.**

- Move-refactor em todos os ~80 arquivos.
- Atualizar `pom.xml` (groupId, artifactId, name).
- Atualizar `application.yml` (`logging.level.com.cortexdigital`).
- Renomear `ChurchManagerApplication` → `CortexDigitalApplication`.

**Mitigação de risco:** será feito **uma única vez no início**, antes de qualquer outra mudança, garantindo que a compilação volte ao verde antes de prosseguir.

---

## 7. Estratégia de JWT Estendido

```json
{
  "sub": "9d6c4b...",                     // userId (mantido)
  "email": "admin@cortex.com",
  "role": "ADMIN",
  "tenantId": "1a2b3c-...",               // NOVO
  "businessType": "CLINIC",               // NOVO
  "churchId": "1a2b3c-...",               // MANTIDO temporariamente para retrocompat
  "iat": 1738...,
  "exp": 1738...
}
```

- `churchId` permanece no token por **1 release** (alias de `tenantId`) para não quebrar quem estiver consumindo o JWT externamente. Deprecado em release seguinte.
- `CustomUserDetails` ganha getters `getTenantId()` e `getBusinessType()`. `getChurchId()` permanece como `@Deprecated → return getTenantId()`.
- `JwtAuthenticationFilter` permanece intocado — ele só valida e popula o SecurityContext; quem lê claims é o Provider.

---

## 8. Segurança · Tenant Isolation Guarantee

Cada `@RestController` continuará no padrão atual:

```java
@AuthenticationPrincipal CustomUserDetails userDetails
service.list(userDetails.getTenantId(), ...);
```

**Não será introduzido `ThreadLocal` ou Hibernate `@Filter`** nesta fase, para evitar overengineering e preservar 100% das queries existentes. A garantia de isolamento permanece **no service layer**, que é o padrão atual do projeto.

A camada extra de defesa (`@Filter` automático) fica como item da Fase 4 (hardening).

---

## 9. Subir Versões: Java 17 → 21

O `pom.xml` atual declara `<java.version>17</java.version>`. Será atualizado para `21`. Spring Boot 3.3.5 (atual) é totalmente compatível.

---

## 10. Resumo Executivo da Transformação

| Dimensão | Antes (Church Manager) | Depois (Cortex Digital) |
|---|---|---|
| Domínio | Igrejas | Multi-nicho (6+ segmentos) |
| Pacote raiz | `com.churchmanager` | `com.cortexdigital` |
| Java | 17 | 21 |
| Schema | `update` (Hibernate auto) | Flyway versionado · `validate` |
| Entidade central | `Member` | `Customer` (+ `customData JSONB`) |
| Multi-tenant | parcial (Tenant existe mas chamado de "church") | completo · `tenant_id` em todas as tabelas |
| JWT claims | `sub`, `email`, `role`, `churchId` | + `tenantId`, `businessType` |
| Estrutura de pacotes | flat por camada | domain-driven (`auth/`, `tenant/`, `customer/`, `financial/`, `legacy/`) |
| Endpoint Customer | `/api/members` | `/api/customers` (+ alias `/api/members`) |
| Seed inicial | none | Tenant `clinica-demo` + `admin@cortex.com` (CLINIC) |
| Senha de banco | hardcoded | `${DB_PASSWORD}` |
| Refresh Token | existe (sem `tenantId` no claim) | mantido · com claims atualizadas |

**Esforço estimado da Fase 1:**
- ~80 arquivos Java tocados (maioria por rename de pacote)
- ~25 arquivos com mudanças semânticas reais
- ~10 migrations Flyway novas (V001..V010)
- ~5 novos arquivos (Customer entity/service/controller/repository/dto + TenantController/Service)
- 0 quebras de API consumida pelo frontend atual (o frontend será adaptado na Fase 2)

---

## 11. Riscos e Mitigações

| Risco | Severidade | Mitigação |
|---|---|---|
| Quebra de compilação após rename de pacote | Alta | Executado em commit isolado · `mvn compile` antes de prosseguir |
| Dados existentes em produção (se houver) perdidos no rename de coluna | Crítica | Flyway `RENAME COLUMN` é não-destrutivo · backup obrigatório antes |
| Frontend atual (Supabase) deixar de funcionar | Não-bloqueante | Frontend é Fase 2 · Fase 1 não toca |
| Queries nativas escondidas referenciando `church_id` | Média | `grep -r "church_id"` no código antes do rename · zero ocorrências em código Java (só em `@Table`/`@Column`) |
| JSONB sem suporte nativo no JPA | Baixa | Usar `hypersistence-utils` (lib madura) OU custom `AttributeConverter` (decisão: AttributeConverter `Map<String,Object> ↔ jsonb` para zero deps extras) |
| H2 nos testes não suporta JSONB | Média | Testes do Customer usarão TestContainers Postgres OU H2 mode Postgres com workaround. Decisão: **migrar testes para `@DataJpaTest` + TestContainers Postgres**. Como item da Fase 1.5. Por ora, testes existentes (`MemberServiceTest`) continuarão funcionando em H2 pois não usam JSONB. |

---

## 12. Próximos Documentos

- **Documento 2:** Mapa de Entidades (ER + relações + JSONB schemas por nicho)
- **Documento 3:** Estratégia de Migração (sequência Flyway + ordem de PRs)
- **Documento 4:** Lista de Arquivos Alterados (tabela completa: novo/alterado/movido/removido)
