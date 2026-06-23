# LISTA DE ARQUIVOS ALTERADOS — Cortex Digital

**Documento 4 de 4 — Fase 1**

Legenda:
- 🆕 **NOVO** · arquivo criado
- ✏️ **ALTERADO** · conteúdo modificado
- 📦 **MOVIDO** · realocado para outro pacote (com ou sem rename)
- 🗑️ **REMOVIDO** · excluído

> Todos os caminhos abaixo são relativos a `backend/src/main/java/` salvo indicação contrária.

---

## 1. Configuração & Build (raiz `backend/`)

| Arquivo | Status | Detalhe |
|---|---|---|
| `pom.xml` | ✏️ | groupId `com.cortexdigital`, artifactId `cortex-digital-api`, java 21, deps Flyway + flyway-database-postgresql |
| `src/main/resources/application.yml` | ✏️ | `ddl-auto: validate`, flyway habilitado, senha por env, `logging.level.com.cortexdigital` |
| `src/main/resources/application-test.yml` | ✏️ | ajuste de package logging |
| `src/main/resources/db/migration/V001__baseline.sql` | 🆕 | snapshot DDL inicial |
| `src/main/resources/db/migration/V002__add_business_type_to_tenants.sql` | 🆕 | ADD COLUMN business_type |
| `src/main/resources/db/migration/V003__rename_church_id_to_tenant_id.sql` | 🆕 | RENAME COLUMN em 9 tabelas |
| `src/main/resources/db/migration/V004__rename_members_to_customers.sql` | 🆕 | RENAME TABLE + índices |
| `src/main/resources/db/migration/V005__add_custom_data_to_customers.sql` | 🆕 | ADD COLUMN custom_data JSONB + GIN index |
| `src/main/resources/db/migration/V006__seed_demo_tenant.sql` | 🆕 | tenant + admin + categorias padrão |
| `Dockerfile` | 🆕 | multi-stage maven + JRE 21 |
| `docker-compose.yml` | 🆕 | db postgres:15 + app |
| `.env.example` | 🆕 | DB_PASSWORD, JWT_SECRET, CORS_ORIGINS |
| `README-RUN.md` | 🆕 | passo-a-passo local e Docker |

---

## 2. Application Class

| Arquivo origem | Status | Destino |
|---|---|---|
| `com/churchmanager/ChurchManagerApplication.java` | 📦+🗑️ | rename para `com/cortexdigital/CortexDigitalApplication.java` |

---

## 3. Pacote `security/` (sem renames Java · só move + claims novas)

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/security/JwtTokenProvider.java` | 📦+✏️ | `com/cortexdigital/security/JwtTokenProvider.java` · adiciona claims `tenantId`, `businessType` (mantém `churchId` deprecated) |
| `com/churchmanager/security/JwtAuthenticationFilter.java` | 📦 | `com/cortexdigital/security/JwtAuthenticationFilter.java` |
| `com/churchmanager/security/JwtAuthenticationEntryPoint.java` | 📦 | `com/cortexdigital/security/JwtAuthenticationEntryPoint.java` |
| `com/churchmanager/security/CustomUserDetails.java` | 📦+✏️ | `com/cortexdigital/security/CustomUserDetails.java` · adiciona `tenantId`, `businessType`; `getChurchId()` deprecated |
| `com/churchmanager/security/CustomUserDetailsService.java` | 📦 | `com/cortexdigital/security/CustomUserDetailsService.java` |

---

## 4. Pacote `config/`

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/config/SecurityConfig.java` | 📦 | `com/cortexdigital/config/SecurityConfig.java` |
| `com/churchmanager/config/CorsConfig.java` | 📦 | `com/cortexdigital/config/CorsConfig.java` |
| `com/churchmanager/config/WebConfig.java` | 📦 | `com/cortexdigital/config/WebConfig.java` |
| `com/churchmanager/config/OpenApiConfig.java` | 📦+✏️ | `com/cortexdigital/config/OpenApiConfig.java` · título/descrição "Cortex Digital API" |

---

## 5. Pacote `shared/` (NOVO · ex-`dto/` raiz + `exception/`)

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/dto/ApiResponse.java` | 📦 | `com/cortexdigital/shared/ApiResponse.java` |
| `com/churchmanager/dto/PageResponse.java` | 📦 | `com/cortexdigital/shared/PageResponse.java` |
| `com/churchmanager/exception/GlobalExceptionHandler.java` | 📦+✏️ | `com/cortexdigital/shared/GlobalExceptionHandler.java` · imports atualizados |
| `com/churchmanager/exception/BadRequestException.java` | 📦 | `com/cortexdigital/shared/exception/BadRequestException.java` |
| `com/churchmanager/exception/ForbiddenException.java` | 📦 | `com/cortexdigital/shared/exception/ForbiddenException.java` |
| `com/churchmanager/exception/UnauthorizedException.java` | 📦 | `com/cortexdigital/shared/exception/UnauthorizedException.java` |
| `com/churchmanager/exception/ResourceNotFoundException.java` | 📦 | `com/cortexdigital/shared/exception/ResourceNotFoundException.java` |
| `com/cortexdigital/shared/JsonbMapConverter.java` | 🆕 | `AttributeConverter<Map<String,Object>, String>` usando Jackson |
| `com/churchmanager/entity/BaseEntity.java` | 📦 | `com/cortexdigital/shared/BaseEntity.java` |

---

## 6. Pacote `tenant/` (NOVO)

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/entity/Tenant.java` | 📦+✏️ | `com/cortexdigital/tenant/Tenant.java` · adiciona `businessType` |
| `com/churchmanager/entity/enums/BusinessType.java` | 📦+✏️ | `com/cortexdigital/tenant/BusinessType.java` · adiciona `COMMERCIAL` |
| `com/churchmanager/repository/ChurchRepository.java` | 📦+✏️ | `com/cortexdigital/tenant/TenantRepository.java` · classe renomeada |
| `com/cortexdigital/tenant/TenantController.java` | 🆕 | endpoints `/api/tenants/me`, `PUT /api/tenants/me` |
| `com/cortexdigital/tenant/TenantService.java` | 🆕 | findByIdForCurrentUser, update |
| `com/cortexdigital/tenant/dto/TenantResponseDTO.java` | 🆕 | id, name, slug, businessType, plan, logoUrl, address, ... |
| `com/cortexdigital/tenant/dto/TenantUpdateRequestDTO.java` | 🆕 | campos editáveis pelo ADMIN |

---

## 7. Pacote `auth/`

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/controller/AuthController.java` | 📦 | `com/cortexdigital/auth/AuthController.java` |
| `com/churchmanager/service/AuthService.java` | 📦+✏️ | `com/cortexdigital/auth/AuthService.java` · `church` → `tenant`, `RegisterRequest.churchName` → `tenantName`, novo mapping de UserResponse |
| `com/churchmanager/dto/auth/AuthResponse.java` | 📦 | `com/cortexdigital/auth/dto/AuthResponse.java` |
| `com/churchmanager/dto/auth/LoginRequest.java` | 📦 | `com/cortexdigital/auth/dto/LoginRequest.java` |
| `com/churchmanager/dto/auth/RegisterRequest.java` | 📦+✏️ | `com/cortexdigital/auth/dto/RegisterRequest.java` · `churchName` → `tenantName` + `businessType` opcional |
| `com/churchmanager/dto/auth/RefreshTokenRequest.java` | 📦 | `com/cortexdigital/auth/dto/RefreshTokenRequest.java` |
| `com/churchmanager/dto/auth/ProfileUpdateRequest.java` | 📦 | `com/cortexdigital/auth/dto/ProfileUpdateRequest.java` |

---

## 8. Pacote `user/`

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/entity/UserProfile.java` | 📦+✏️ | `com/cortexdigital/user/UserProfile.java` · campo `church` → `tenant` |
| `com/churchmanager/entity/enums/UserRole.java` | 📦 | `com/cortexdigital/user/UserRole.java` |
| `com/churchmanager/repository/UserProfileRepository.java` | 📦+✏️ | `com/cortexdigital/user/UserRepository.java` · classe renomeada, JPQL `u.church.id` → `u.tenant.id` |
| `com/churchmanager/service/UserService.java` | 📦+✏️ | `com/cortexdigital/user/UserService.java` |
| `com/churchmanager/controller/UserController.java` | 📦+✏️ | `com/cortexdigital/user/UserController.java` |
| `com/churchmanager/dto/user/UserResponse.java` | 📦+✏️ | `com/cortexdigital/user/dto/UserResponse.java` · adiciona `tenantId`, `tenantName`, `tenantSlug`, `tenantLogoUrl`, `businessType`; deprecated `churchId`/`churchName` |
| `com/churchmanager/dto/user/UserUpdateRequest.java` | 📦 | `com/cortexdigital/user/dto/UserUpdateRequest.java` |
| `com/churchmanager/dto/user/RoleUpdateRequest.java` | 📦 | `com/cortexdigital/user/dto/RoleUpdateRequest.java` |

---

## 9. Pacote `customer/` (NOVO · ex-`Member`)

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/entity/Member.java` | 📦+✏️ | `com/cortexdigital/customer/Customer.java` · `@Table("customers")`, `church` → `tenant`, +`customData JSONB` |
| `com/churchmanager/repository/MemberRepository.java` | 📦+✏️ | `com/cortexdigital/customer/CustomerRepository.java` · classe renomeada, `church` → `tenant` |
| `com/churchmanager/service/MemberService.java` | 📦+✏️ | `com/cortexdigital/customer/CustomerService.java` · classe renomeada, suporte a customData no map |
| `com/churchmanager/controller/MemberController.java` | 📦+✏️ | `com/cortexdigital/customer/CustomerController.java` · path `/api/customers`, classe renomeada |
| `com/churchmanager/dto/member/MemberRequestDTO.java` | 📦+✏️ | `com/cortexdigital/customer/dto/CustomerRequestDTO.java` · +`customData` Map<String,Object> |
| `com/churchmanager/dto/member/MemberResponseDTO.java` | 📦+✏️ | `com/cortexdigital/customer/dto/CustomerResponseDTO.java` · +`customData` |
| `com/churchmanager/dto/member/MemberListResponseDTO.java` | 📦 | `com/cortexdigital/customer/dto/CustomerListResponseDTO.java` |
| `com/churchmanager/dto/member/MemberFilterDTO.java` | 📦 | `com/cortexdigital/customer/dto/CustomerFilterDTO.java` |
| `com/churchmanager/dto/member/MemberStatusUpdateDTO.java` | 📦 | `com/cortexdigital/customer/dto/CustomerStatusUpdateDTO.java` |
| `com/churchmanager/dto/member/MemberStatisticsDTO.java` | 📦 | `com/cortexdigital/customer/dto/CustomerStatisticsDTO.java` |
| `com/churchmanager/entity/enums/MemberType.java` | 📦 | `com/cortexdigital/customer/MemberType.java` (mantido) |
| `com/churchmanager/entity/enums/MemberStatus.java` | 📦 | `com/cortexdigital/customer/MemberStatus.java` (mantido) |
| `com/churchmanager/entity/enums/MaritalStatus.java` | 📦 | `com/cortexdigital/customer/MaritalStatus.java` (mantido) |
| `com/churchmanager/exception/MemberNotFoundException.java` | 📦 | `com/cortexdigital/customer/exception/MemberNotFoundException.java` |
| `com/churchmanager/exception/DuplicateMemberException.java` | 📦 | `com/cortexdigital/customer/exception/DuplicateMemberException.java` |
| `com/churchmanager/exception/InvalidMemberStatusException.java` | 📦 | `com/cortexdigital/customer/exception/InvalidMemberStatusException.java` |
| `com/churchmanager/service/FileStorageService.java` | 📦 | `com/cortexdigital/shared/FileStorageService.java` |

---

## 10. Pacote `financial/`

| Origem | Status | Destino |
|---|---|---|
| `com/churchmanager/entity/FinancialCategory.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialCategory.java` · `church` → `tenant` |
| `com/churchmanager/entity/FinancialTransaction.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialTransaction.java` · `church` → `tenant`; `member` referencia `Customer` |
| `com/churchmanager/entity/enums/TransactionType.java` | 📦 | `com/cortexdigital/financial/TransactionType.java` |
| `com/churchmanager/entity/enums/PaymentMethod.java` | 📦 | `com/cortexdigital/financial/PaymentMethod.java` |
| `com/churchmanager/repository/FinancialCategoryRepository.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialCategoryRepository.java` · `church.id` → `tenant.id` |
| `com/churchmanager/repository/FinancialTransactionRepository.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialTransactionRepository.java` · idem |
| `com/churchmanager/service/FinancialCategoryService.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialCategoryService.java` |
| `com/churchmanager/service/FinancialTransactionService.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialTransactionService.java` |
| `com/churchmanager/service/FinancialReportService.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialReportService.java` |
| `com/churchmanager/controller/FinancialCategoryController.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialCategoryController.java` |
| `com/churchmanager/controller/FinancialTransactionController.java` | 📦+✏️ | `com/cortexdigital/financial/FinancialTransactionController.java` |
| Todos os DTOs `dto/financial/*.java` | 📦 | `com/cortexdigital/financial/dto/*.java` |
| `com/churchmanager/exception/FinancialCategoryNotFoundException.java` | 📦 | `com/cortexdigital/financial/exception/FinancialCategoryNotFoundException.java` |
| `com/churchmanager/exception/FinancialTransactionNotFoundException.java` | 📦 | idem |
| `com/churchmanager/exception/CategoryInUseException.java` | 📦 | idem |
| `com/churchmanager/exception/InvalidTransactionException.java` | 📦 | idem |

---

## 11. Pacote `legacy.church/` (preservado · funcional)

Todos os artefatos abaixo são **movidos sem renome** para `com.cortexdigital.legacy.church.*`. Apenas:
- substituir `Member` → `Customer` no tipo do campo `member` (campo Java continua chamado `member` para minimizar mudanças)
- substituir `church` → `tenant` no campo Tenant

| Origem (em `com/churchmanager/`) | Destino (`com/cortexdigital/legacy/church/`) |
|---|---|
| `entity/SmallGroup.java` | `entity/SmallGroup.java` (+ rename `church → tenant`) |
| `entity/SmallGroupMember.java` | `entity/SmallGroupMember.java` (+ `member: Customer`) |
| `entity/MinistryDepartment.java` | idem (+ rename) |
| `entity/MinistryDepartmentMember.java` | idem (+ `member: Customer`) |
| `entity/MinistrySchedule.java` | idem |
| `entity/Event.java` | idem |
| `entity/ChildrenCheckin.java` | idem |
| `entity/enums/EventType.java`, `EventStatus.java`, `ScheduleStatus.java`, `CheckinStatus.java` | `enums/*` |
| `repository/SmallGroupRepository.java`, `SmallGroupMemberRepository.java` | `repository/*` |
| `repository/MinistryDepartmentRepository.java`, `MinistryDepartmentMemberRepository.java`, `MinistryScheduleRepository.java` | idem |
| `repository/EventRepository.java` | idem |
| `service/SmallGroupService.java`, `MinistryDepartmentService.java`, `MinistryScheduleService.java`, `EventService.java`, `DashboardService.java` | `service/*` |
| `controller/SmallGroupController.java`, `MinistryDepartmentController.java`, `MinistryScheduleController.java`, `EventController.java`, `DashboardController.java` | `controller/*` |
| Todos os DTOs `dto/ministry/`, `dto/smallgroup/`, `dto/event/`, `dto/dashboard/` | `dto/*` |
| Todas as exceções `com.churchmanager.exception.*` específicas de igreja | `exception/*` |

> **Nota:** o `DashboardController` original mistura métricas financeiras (úteis para qualquer nicho) com métricas de igreja. Será **dividido em Fase 3**. Por ora vai inteiro para `legacy.church` e o frontend chama somente os campos relevantes.

---

## 12. Testes

| Origem | Status | Destino |
|---|---|---|
| `test/java/com/churchmanager/ChurchManagerApplicationTests.java` | 📦+✏️ | `test/java/com/cortexdigital/CortexDigitalApplicationTests.java` |
| `test/java/com/churchmanager/service/MemberServiceTest.java` | 📦+✏️ | `test/java/com/cortexdigital/customer/CustomerServiceTest.java` |
| `test/java/com/churchmanager/service/FinancialCategoryServiceTest.java` | 📦+✏️ | `test/java/com/cortexdigital/financial/FinancialCategoryServiceTest.java` |
| `test/java/com/churchmanager/service/FinancialTransactionServiceTest.java` | 📦+✏️ | idem |
| `test/java/com/churchmanager/service/EventServiceTest.java` | 📦+✏️ | `test/java/com/cortexdigital/legacy/church/EventServiceTest.java` |
| `test/java/com/churchmanager/service/SmallGroupServiceTest.java` | 📦+✏️ | idem |
| `test/java/com/churchmanager/service/MinistryDepartmentServiceTest.java` | 📦+✏️ | idem |
| `test/java/com/churchmanager/service/MinistryScheduleServiceTest.java` | 📦+✏️ | idem |
| `test/java/com/churchmanager/service/DashboardServiceTest.java` | 📦+✏️ | idem |

---

## 13. Totais

| Métrica | Quantidade |
|---|---|
| Arquivos NOVOS | ~17 (migrations Flyway, Tenant DTOs/Controller/Service, JsonbMapConverter, Docker, README) |
| Arquivos ALTERADOS (lógica) | ~30 |
| Arquivos MOVIDOS (somente pacote) | ~55 |
| Arquivos REMOVIDOS | 0 (nenhuma funcionalidade removida · só renomes) |
| Migrations Flyway | 6 (V001..V006) |
| Total tocado | ~100 arquivos |

---

## 14. Cobertura dos Requisitos da Especificação

| Requisito | Status |
|---|---|
| 1. Não remover segurança existente | ✅ SecurityConfig/JwtFilter/Provider/UserDetails preservados |
| 2. Implementar Multi-Tenant (Church → Tenant) | ✅ rename completo |
| 3. BusinessType com 7 valores | ✅ +COMMERCIAL |
| 4. JWT com tenantId + businessType | ✅ + alias churchId deprecated |
| 5. Member → Customer + customData JSONB | ✅ rename + JSONB |
| 6. Módulo Financeiro reaproveitado | ✅ apenas refs tenant |
| 7. Não utilizar Supabase | (Fase 2 · frontend) |
| 8. API REST completa (Auth, Tenant, User, Customer, Financial) | ✅ todos presentes |
| 9. Adaptar frontend (Axios + JWT) | (Fase 2) |
| 10. Frontend multi-nicho | (Fase 2/3) |
| 11. Estrutura de pacotes desejada | ✅ auth, tenant, user, customer, financial, +legacy.church |
| 12. Não quebrar o projeto | ✅ 7 PRs incrementais com build verde em cada |
| 13. Saída esperada | ✅ todos os 4 docs entregues + código nos PRs subsequentes |

---

## 15. Itens Aguardando Sua Decisão Antes do Início do Código

| # | Decisão | Recomendação |
|---|---|---|
| Q1 | Renomear pacote `com.churchmanager` → `com.cortexdigital`? | **SIM** (recomendado) |
| Q2 | Renomear coluna física `church_id` → `tenant_id` no Postgres? | **SIM** (recomendado) |
| Q3 | Mover módulos church (Event/SmallGroup/Ministry) para `legacy.church`? | **SIM** (preserva sem poluir núcleo) |
| Q4 | Criar alias `/api/members` apontando para `/api/customers`? | **NÃO** (sua app ainda não está em produção) |
| Q5 | Renomear classes `Member.member` para `customer` nas entidades legacy? | **NÃO** (manter só por minimização de cirurgia) |
| Q6 | Adicionar valor `COMMERCIAL` ao BusinessType e usá-lo como default? | **SIM** |
| Q7 | Usar AttributeConverter Jackson para JSONB (sem `hypersistence-utils`)? | **SIM** (zero deps extras) |
| Q8 | Atualizar Java 17 → Java 21 no pom? | **SIM** (você confirmou na resposta) |
| Q9 | Senha BCrypt do admin seed: gostaria de definir uma específica? | Sugerido `admin@123` — me confirme ou indique outra |
| Q10 | Manter testes em H2 ou migrar para TestContainers Postgres já na Fase 1? | **H2** mantém · testes Customer JSONB são `@Tag("integration")` opcional |

---

**Aprovação solicitada.** Após sua confirmação, começo a Fase 1 pela PR-1.
