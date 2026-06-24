# 🏛️ ChurchManager API

Backend Spring Boot do SaaS de Administração de Igrejas.

## 📋 Pré-requisitos

- **Java 17+** (JDK)
- **Maven 3.8+**
- **PostgreSQL 14+**

## 🚀 Setup Rápido

### 1. Clonar e configurar

```bash
cd igreja-backend-java
cp .env.example .env
# Edite o .env com suas configurações de banco de dados
```

### 2. Criar banco de dados

```sql
CREATE DATABASE churchmanager;
```

### 3. Executar

```bash
# Com Maven Wrapper (se disponível)
./mvnw spring-boot:run

# Ou com Maven instalado
mvn spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

### 4. Acessar documentação Swagger

Abra no navegador: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

## 📁 Estrutura do Projeto

```
src/main/java/com/churchmanager/
├── ChurchManagerApplication.java    # Entry point
├── config/                          # Configurações (Security, CORS, OpenAPI)
│   ├── SecurityConfig.java
│   ├── CorsConfig.java
│   └── OpenApiConfig.java
├── controller/                      # REST Controllers
│   ├── AuthController.java
│   └── UserController.java
├── dto/                             # Data Transfer Objects
│   ├── ApiResponse.java
│   ├── PageResponse.java
│   ├── auth/                        # DTOs de autenticação
│   └── user/                        # DTOs de usuário
├── entity/                          # Entidades JPA
│   ├── BaseEntity.java
│   ├── Church.java
│   ├── UserProfile.java
│   ├── Member.java
│   ├── SmallGroup.java
│   ├── SmallGroupMember.java
│   ├── FinancialCategory.java
│   ├── FinancialTransaction.java
│   ├── Event.java
│   ├── MinistryDepartment.java
│   ├── MinistrySchedule.java
│   ├── ChildrenCheckin.java
│   └── enums/                       # Enumerações
├── exception/                       # Exceções e handler global
│   ├── GlobalExceptionHandler.java
│   ├── ResourceNotFoundException.java
│   ├── BadRequestException.java
│   ├── UnauthorizedException.java
│   └── ForbiddenException.java
├── repository/                      # Spring Data JPA Repositories
│   ├── ChurchRepository.java
│   ├── UserProfileRepository.java
│   └── MemberRepository.java
├── security/                        # JWT e Spring Security
│   ├── JwtTokenProvider.java
│   ├── JwtAuthenticationFilter.java
│   ├── JwtAuthenticationEntryPoint.java
│   ├── CustomUserDetails.java
│   └── CustomUserDetailsService.java
└── service/                         # Lógica de negócios
    ├── AuthService.java
    └── UserService.java
```

## 🔐 Autenticação

A API usa **JWT (JSON Web Token)** para autenticação.

### Fluxo de autenticação:

1. **Registro** — `POST /api/auth/register`
   - Cria uma nova igreja + usuário admin
   - Retorna access token + refresh token

2. **Login** — `POST /api/auth/login`
   - Autentica com email/senha
   - Retorna access token + refresh token

3. **Usar o token** — Incluir no header:
   ```
   Authorization: Bearer <seu_access_token>
   ```

4. **Renovar token** — `POST /api/auth/refresh`
   - Enviar o refresh token para obter novos tokens

### Exemplo de registro:

```json
POST /api/auth/register
{
  "churchName": "Igreja Comunidade Vida",
  "fullName": "João Silva",
  "email": "joao@email.com",
  "password": "123456",
  "confirmPassword": "123456"
}
```

### Exemplo de login:

```json
POST /api/auth/login
{
  "email": "joao@email.com",
  "password": "123456"
}
```

## 👥 Níveis de Acesso (Roles)

| Role | Descrição |
|------|-----------|
| `admin` | Administrador — acesso total |
| `pastor` | Pastor — acesso quase total |
| `treasurer` | Tesoureiro — foco em finanças |
| `secretary` | Secretário — gestão geral |
| `leader` | Líder — gestão de células |
| `reception` | Recepção — check-in e visitantes |
| `viewer` | Visualizador — apenas leitura |

## 📡 Endpoints da API

### Autenticação (`/api/auth`)
| Método | Endpoint | Descrição | Autenticação |
|--------|----------|-----------|:---:|
| POST | `/api/auth/register` | Registrar igreja + admin | ❌ |
| POST | `/api/auth/login` | Login | ❌ |
| POST | `/api/auth/refresh` | Renovar token | ❌ |
| GET | `/api/auth/me` | Perfil do usuário autenticado | ✅ |
| PUT | `/api/auth/profile` | Atualizar perfil próprio | ✅ |

### Usuários (`/api/users`)
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/users` | Listar usuários | Todos |
| GET | `/api/users/{id}` | Obter usuário | Todos |
| PUT | `/api/users/{id}` | Atualizar usuário | Admin, Pastor |
| DELETE | `/api/users/{id}` | Desativar usuário | Admin, Pastor |
| PUT | `/api/users/{id}/role` | Alterar role | Admin, Pastor |

### Membros (`/api/members`) — Fase 2 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/members` | Listar membros (filtros + paginação) | Todos autenticados |
| GET | `/api/members/{id}` | Obter membro por ID | Todos autenticados |
| POST | `/api/members` | Criar novo membro | Admin, Pastor, Secretary, Leader, Reception |
| PUT | `/api/members/{id}` | Atualizar membro | Admin, Pastor, Secretary, Leader |
| DELETE | `/api/members/{id}` | Desativar membro (soft delete) | Admin, Pastor, Secretary |
| GET | `/api/members/statistics` | Estatísticas dos membros | Todos autenticados |
| GET | `/api/members/birthdays` | Aniversariantes do mês | Todos autenticados |
| POST | `/api/members/{id}/photo` | Upload de foto do membro | Admin, Pastor, Secretary, Leader, Reception |
| PATCH | `/api/members/{id}/status` | Atualizar status do membro | Admin, Pastor, Secretary |

#### Filtros disponíveis (GET `/api/members`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `search` | String | Busca por nome, email ou telefone |
| `memberType` | String | `visitor`, `congregant`, `member` |
| `status` | String | `active`, `inactive` |
| `maritalStatus` | String | `single`, `married`, `divorced`, `widowed` |
| `smallGroupId` | UUID | Filtrar por pequeno grupo |
| `withoutGroup` | Boolean | Apenas membros sem grupo |
| `birthMonth` | Integer | Mês de aniversário (1-12) |
| `sortBy` | String | Campo de ordenação (`fullName`, `email`, `createdAt`, `birthDate`) |
| `sortDir` | String | `asc` ou `desc` |
| `page` | Integer | Página (default: 0) |
| `size` | Integer | Itens por página (default: 20) |

#### Upload de Foto
- **Formatos aceitos**: JPG, PNG, GIF, WEBP
- **Tamanho máximo**: 5MB
- **Content-Type**: `multipart/form-data`
- Fotos são salvas no diretório `uploads/photos/` com nome UUID gerado automaticamente

### Categorias Financeiras (`/api/financial/categories`) — Fase 3 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/financial/categories` | Listar categorias (filtros + paginação) | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/categories/{id}` | Obter categoria por ID | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/categories/by-type/{type}` | Listar categorias por tipo (`income`/`expense`) | Admin, Pastor, Treasurer, Secretary |
| POST | `/api/financial/categories` | Criar categoria | Admin, Pastor, Treasurer |
| PUT | `/api/financial/categories/{id}` | Atualizar categoria | Admin, Pastor, Treasurer |
| DELETE | `/api/financial/categories/{id}` | Deletar categoria (bloqueado se houver transações) | Admin, Pastor, Treasurer |

> Ao registrar uma nova igreja, **11 categorias padrão** são criadas automaticamente (4 de receita: Dízimos, Ofertas, Doações, Campanhas; 7 de despesa: Aluguel, Água, Luz, Internet/Telefone, Manutenção, Salários, Materiais).

### Transações Financeiras (`/api/financial/transactions`) — Fase 3 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/financial/transactions` | Listar transações (filtros + paginação) | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/transactions/{id}` | Obter transação por ID | Admin, Pastor, Treasurer, Secretary |
| POST | `/api/financial/transactions` | Criar transação | Admin, Pastor, Treasurer |
| PUT | `/api/financial/transactions/{id}` | Atualizar transação | Admin, Pastor, Treasurer |
| DELETE | `/api/financial/transactions/{id}` | Deletar transação | Admin, Pastor, Treasurer |
| POST | `/api/financial/transactions/{id}/attachment` | Upload de comprovante (PDF/imagem) | Admin, Pastor, Treasurer |
| GET | `/api/financial/transactions/summary` | Resumo do período (receitas, despesas, saldo) | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/transactions/report` | Relatório detalhado com agrupamentos | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/transactions/dashboard` | Dashboard financeiro (mês/ano, top categorias, evolução) | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/transactions/export/excel` | Exportar relatório em Excel (.xlsx) | Admin, Pastor, Treasurer, Secretary |
| GET | `/api/financial/transactions/export/pdf` | Exportar relatório em PDF | Admin, Pastor, Treasurer, Secretary |

#### Filtros disponíveis (GET `/api/financial/transactions`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `search` | String | Busca por descrição ou observações |
| `startDate` | Date (yyyy-MM-dd) | Data inicial do período |
| `endDate` | Date (yyyy-MM-dd) | Data final do período |
| `type` | String | `income` (receita) ou `expense` (despesa) |
| `categoryId` | UUID | Filtrar por categoria |
| `paymentMethod` | String | `cash`, `debit`, `credit`, `pix`, `transfer`, `check` |
| `memberId` | UUID | Filtrar por membro relacionado |
| `sortBy` | String | Campo de ordenação (`referenceDate`, `amount`, `description`, `createdAt`, `type`) |
| `sortDir` | String | `asc` ou `desc` |
| `page` / `size` | Integer | Paginação (default: 0 / 20) |

#### Regras de Negócio (Financeiro)
- O **valor** da transação deve ser maior que zero.
- A **data de referência** é obrigatória; despesas não podem ter data futura.
- A **categoria** (quando informada) deve pertencer à igreja e ter o mesmo tipo da transação.
- Categorias com transações associadas **não podem ser excluídas** (apenas desativadas).
- Todas as operações são isoladas por igreja (**multi-tenancy** via `church_id`).

#### Upload de Comprovante
- **Formatos aceitos**: PDF, JPG, PNG, GIF, WEBP
- **Tamanho máximo**: 10MB
- **Content-Type**: `multipart/form-data`
- Comprovantes são salvos no diretório `uploads/attachments/` (acesso autenticado — dados sensíveis)

#### Exportação de Relatórios
- **Excel** (Apache POI): planilhas de Resumo, Transações e agrupamento Por Categoria, com formatação monetária em R$.
- **PDF** (OpenPDF): documento com cabeçalho, resumo, agrupamento por categoria e tabela de transações.
- Ambos respeitam os filtros de período (`startDate`, `endDate`), tipo e categoria.

### Eventos e Cultos (`/api/events`) — Fase 4 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/events` | Listar eventos (filtros + paginação) | Todos autenticados |
| GET | `/api/events/{id}` | Obter evento por ID | Todos autenticados |
| POST | `/api/events` | Criar novo evento | Admin, Pastor, Secretary, Leader |
| PUT | `/api/events/{id}` | Atualizar evento | Admin, Pastor, Secretary, Leader |
| DELETE | `/api/events/{id}` | Deletar evento | Admin, Pastor |
| GET | `/api/events/upcoming` | Eventos próximos (futuros, não cancelados) | Todos autenticados |
| GET | `/api/events/past` | Eventos passados | Todos autenticados |
| GET | `/api/events/statistics` | Estatísticas de eventos | Todos autenticados |

#### Tipos de Evento
| Valor | Descrição |
|-------|-----------|
| `worship` | Culto |
| `conference` | Conferência |
| `seminar` | Seminário |
| `meeting` | Reunião |
| `rehearsal` | Ensaio |
| `event` | Evento genérico |
| `other` | Outro |

#### Filtros disponíveis (GET `/api/events`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `search` | String | Busca por título, descrição ou localização |
| `startDate` | Date (yyyy-MM-dd) | Data inicial |
| `endDate` | Date (yyyy-MM-dd) | Data final |
| `eventType` | String | Tipo do evento (ver tabela acima) |
| `status` | String | `scheduled`, `ongoing`, `completed`, `cancelled` |
| `sortBy` | String | Campo de ordenação (`startDatetime`, `title`, `eventType`, `status`, `createdAt`) |
| `sortDir` | String | `asc` ou `desc` |
| `page` / `size` | Integer | Paginação (default: 0 / 20) |

#### Regras de Negócio (Eventos)
- **Título** e **localização** são obrigatórios.
- A **data/hora de início** é obrigatória; a data de término, quando informada, deve ser posterior ao início.
- O **tipo de evento** é obrigatório e deve ser um valor válido.
- Todas as operações são isoladas por igreja (**multi-tenancy** via `church_id`).
- Estatísticas incluem: total de eventos, próximos, passados, cancelados, distribuição por tipo e evolução mensal (últimos 6 meses).

### Grupos Pequenos / Células (`/api/small-groups`) — Fase 5 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/small-groups` | Listar grupos (filtros + paginação) | Admin, Pastor, Secretary, Leader |
| GET | `/api/small-groups/{id}` | Obter grupo por ID (com líder e total de membros) | Admin, Pastor, Secretary, Leader |
| POST | `/api/small-groups` | Criar novo grupo | Admin, Pastor, Leader |
| PUT | `/api/small-groups/{id}` | Atualizar grupo | Admin, Pastor, Leader |
| DELETE | `/api/small-groups/{id}` | Deletar grupo (e seus membros) | Admin, Pastor |
| GET | `/api/small-groups/{id}/members` | Listar membros do grupo | Admin, Pastor, Secretary, Leader |
| POST | `/api/small-groups/{id}/members/{memberId}` | Adicionar membro ao grupo | Admin, Pastor, Leader |
| DELETE | `/api/small-groups/{id}/members/{memberId}` | Remover membro do grupo | Admin, Pastor, Leader |
| PUT | `/api/small-groups/{id}/leader` | Definir / alterar líder | Admin, Pastor, Leader |
| GET | `/api/small-groups/statistics` | Estatísticas de grupos | Admin, Pastor, Secretary, Leader |
| GET | `/api/small-groups/without-leader` | Grupos sem líder | Admin, Pastor, Secretary, Leader |

#### Filtros disponíveis (GET `/api/small-groups`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `search` | String | Busca por nome ou descrição |
| `status` | String | `active`, `inactive`, `paused` |
| `meetingDay` | String | Dia de reunião (ex.: `monday`) |
| `withoutLeader` | Boolean | Somente grupos sem líder |
| `sortBy` | String | Campo de ordenação (`name`, `status`, `meetingDay`, `capacity`, `createdAt`) |
| `sortDir` | String | `asc` ou `desc` |
| `page` / `size` | Integer | Paginação (default: 0 / 20) |

#### Corpo de requisição — Criar/Atualizar grupo (POST/PUT)
| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| `name` | String | ✅ | Nome do grupo (único na igreja, máx. 150) |
| `description` | String | — | Descrição |
| `leaderId` | UUID | — | Líder (deve ser membro válido da igreja) |
| `coLeaderId` | UUID | — | Co-líder (deve ser membro válido da igreja) |
| `meetingDay` | String | — | Dia de reunião |
| `meetingTime` | String | — | Horário no formato `HH:mm` (ex.: `19:30`) |
| `address` / `city` / `neighborhood` | String | — | Endereço, cidade e bairro |
| `capacity` | Integer | — | Capacidade máxima (padrão 15) |
| `status` | String | — | `active`, `inactive`, `paused` (padrão `active`) |

#### Regras de Negócio (Grupos Pequenos)
- O **nome** do grupo é obrigatório e **único por igreja** (validação case-insensitive).
- O **líder** e o **co-líder**, quando informados, devem ser **membros válidos da mesma igreja**.
- Ao **definir um líder** que ainda não pertence ao grupo, ele é **adicionado automaticamente** como membro.
- Não é permitido **adicionar o mesmo membro duas vezes** no mesmo grupo.
- Ao **remover um membro** que é o líder (ou co-líder), a respectiva **liderança é removida** automaticamente.
- Ao **deletar um grupo**, todos os **vínculos de membros são removidos**.
- As **estatísticas** incluem: total de grupos, grupos ativos, total de membros em grupos, média de membros por grupo, grupos sem líder e distribuição por status.
- Todas as operações são isoladas por igreja (**multi-tenancy** via `church_id`).

### Ministérios / Departamentos (`/api/ministries`) — Fase 6 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/ministries` | Listar departamentos (filtros + paginação) | Admin, Pastor, Secretary, Leader |
| GET | `/api/ministries/{id}` | Obter departamento por ID | Admin, Pastor, Secretary, Leader |
| POST | `/api/ministries` | Criar departamento | Admin, Pastor, Leader |
| PUT | `/api/ministries/{id}` | Atualizar departamento | Admin, Pastor, Leader |
| DELETE | `/api/ministries/{id}` | Deletar departamento (e seus membros) | Admin, Pastor |
| GET | `/api/ministries/{id}/members` | Listar membros do departamento | Admin, Pastor, Secretary, Leader |
| POST | `/api/ministries/{id}/members/{memberId}` | Adicionar membro ao departamento | Admin, Pastor, Leader |
| DELETE | `/api/ministries/{id}/members/{memberId}` | Remover membro do departamento | Admin, Pastor, Leader |
| PUT | `/api/ministries/{id}/leader` | Definir líder do departamento | Admin, Pastor, Leader |
| GET | `/api/ministries/statistics` | Estatísticas de ministérios | Admin, Pastor, Secretary, Leader |

#### Filtros disponíveis (GET `/api/ministries`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `search` | String | Busca por nome ou descrição |
| `isActive` | Boolean | Filtrar por ativo/inativo |
| `sortBy` | String | Campo de ordenação (`name`, `createdAt`, `isActive`) |
| `sortDir` | String | `asc` ou `desc` |
| `page` / `size` | Integer | Paginação (default: 0 / 20) |

### Escalas de Serviço (`/api/ministry-schedules`) — Fase 6 ✅
| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/ministry-schedules` | Listar escalas (filtros + paginação) | Admin, Pastor, Secretary, Leader |
| GET | `/api/ministry-schedules/{id}` | Obter escala por ID | Admin, Pastor, Secretary, Leader |
| POST | `/api/ministry-schedules` | Criar nova escala | Admin, Pastor, Leader |
| PUT | `/api/ministry-schedules/{id}` | Atualizar escala | Admin, Pastor, Leader |
| DELETE | `/api/ministry-schedules/{id}` | Deletar escala | Admin, Pastor |
| POST | `/api/ministry-schedules/{id}/assign/{memberId}` | Atribuir membro à escala | Admin, Pastor, Leader |
| DELETE | `/api/ministry-schedules/{id}/remove/{memberId}` | Remover membro da escala | Admin, Pastor, Leader |
| GET | `/api/ministry-schedules/upcoming` | Escalas próximas | Admin, Pastor, Secretary, Leader |
| GET | `/api/ministry-schedules/by-member/{memberId}` | Escalas de um membro | Admin, Pastor, Secretary, Leader |
| GET | `/api/ministry-schedules/by-date` | Escalas por período | Admin, Pastor, Secretary, Leader |

#### Filtros disponíveis (GET `/api/ministry-schedules`)
| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `departmentId` | UUID | Filtrar por departamento |
| `memberId` | UUID | Filtrar por membro |
| `status` | String | `scheduled`, `confirmed`, `absent`, `replaced` |
| `startDate` | Date (yyyy-MM-dd) | Data inicial |
| `endDate` | Date (yyyy-MM-dd) | Data final |
| `search` | String | Busca por função ou notas |
| `sortBy` | String | `scheduledDate`, `role`, `status`, `createdAt` |
| `sortDir` | String | `asc` ou `desc` |
| `page` / `size` | Integer | Paginação (default: 0 / 20) |

#### Regras de Negócio (Ministérios e Escalas)
- O **nome** do departamento é obrigatório e **único por igreja** (case-insensitive).
- O **líder** deve ser um **membro válido da mesma igreja**; se não pertencer ao departamento, é **adicionado automaticamente**.
- Não é permitido **adicionar o mesmo membro duas vezes** no mesmo departamento.
- Ao **remover um membro** que é o líder, a **liderança é removida** automaticamente.
- Ao **deletar um departamento**, todos os **vínculos de membros são removidos**.
- Membros **atribuídos à escala** devem **pertencer ao departamento** informado.
- Ao **remover um membro** de uma escala, o status é alterado para **replaced**.
- Membros podem ter uma **função/posição** no departamento (ex.: Vocal, Guitarra, Mídia, Intercessor).
- As **estatísticas** incluem: total de departamentos, ativos, membros, média por departamento, sem líder, total de escalas, escalas futuras e distribuição por departamento.
- Todas as operações são isoladas por igreja (**multi-tenancy** via `church_id`).

### Fase 7 — Dashboard Geral e Relatórios Consolidados ✅ (FINAL)

**Endpoints (8):**

| Método | Endpoint | Descrição | Roles |
|--------|----------|-----------|-------|
| GET | `/api/dashboard/overview` | KPIs consolidados (membros, finanças, eventos, grupos, ministérios) | ADMIN, PASTOR |
| GET | `/api/dashboard/growth` | Métricas de crescimento com dados de 12 meses para gráficos | ADMIN, PASTOR |
| GET | `/api/dashboard/members-summary` | Resumo detalhado de membros (por tipo, status, gênero, estado civil) | ADMIN, PASTOR, SECRETARY |
| GET | `/api/dashboard/financial-summary` | Resumo financeiro (mês atual, anterior, ano, por categoria) | ADMIN, PASTOR, TREASURER |
| GET | `/api/dashboard/events-summary` | Resumo de eventos (total, próximos, participações, por tipo) | ADMIN, PASTOR, SECRETARY |
| GET | `/api/dashboard/ministries-summary` | Resumo de ministérios (departamentos, membros, escalas) | ADMIN, PASTOR, LEADER |
| GET | `/api/dashboard/small-groups-summary` | Resumo de pequenos grupos (ativos, membros, por status) | ADMIN, PASTOR, LEADER |
| GET | `/api/dashboard/activities` | Atividades recentes (últimos membros, transações, eventos, escalas) | ADMIN, PASTOR |

**KPIs do Overview:**
- **Membros:** total, ativos, novos (mês atual), crescimento %
- **Finanças:** receita/despesa do mês, saldo, crescimento % receita
- **Eventos:** total, próximos (30 dias), participações
- **Pequenos Grupos:** total, ativos, total de membros
- **Ministérios:** total de departamentos, ativos, total de membros, escalas futuras

**Métricas de Crescimento:**
- Evolução mensal de membros (12 meses) para gráficos de linha/barra
- Evolução mensal financeira — receitas e despesas (12 meses)
- Percentuais: crescimento de membros, receita, despesa e saldo

**Segurança por role:**
- `ADMIN` / `PASTOR` — acesso total a todos os 8 endpoints
- `TREASURER` — apenas resumo financeiro
- `SECRETARY` — resumos de membros e eventos
- `LEADER` — resumos de ministérios e pequenos grupos

**Observações:**
- Todos os dados são isolados por igreja (**multi-tenancy** via `church_id`).
- Cálculos de crescimento usam comparação mês atual vs. mês anterior, com tratamento de divisão por zero.
- Dados de gráfico retornam nomes de meses em PT-BR (ex: "Janeiro", "Fevereiro").
- Atividades recentes retornam os 5 itens mais recentes de cada categoria.

---

## 🏁 Conclusão do Projeto

O **ChurchManager API** está completo com todas as 7 fases implementadas:

| Fase | Módulo | Endpoints | Testes |
|------|--------|-----------|--------|
| 1 | Autenticação e Membros | 18 | 28 |
| 2 | Gestão Financeira | 13 | 20 |
| 3 | Eventos e Participações | 15 | 21 |
| 4 | Visitantes e Acompanhamento | 14 | 22 |
| 5 | Pequenos Grupos (Células) | 11 | 10 |
| 6 | Ministérios e Escalas | 12 | 10 |
| 7 | Dashboard e Relatórios | 8 | 10 |
| **Total** | **7 módulos** | **~91** | **121** |

**Tecnologias:** Java 17, Spring Boot 3.3.5, Spring Security (JWT), Spring Data JPA, PostgreSQL, H2 (testes), Swagger/OpenAPI, Maven.

**Arquitetura:** Multi-tenant SaaS, RESTful, Role-Based Access Control (RBAC), DTOs com validação, auditoria automática, paginação/ordenação, tratamento global de exceções.

---

## 🔧 Variáveis de Ambiente

Veja o arquivo `.env.example` para todas as variáveis configuráveis.

## 🏗️ Multi-Tenancy

Cada igreja é um **tenant isolado**. Todos os dados são filtrados por `church_id`, extraído automaticamente do token JWT do usuário autenticado.

## 📦 Build para Produção

```bash
mvn clean package -DskipTests
java -jar target/church-manager-api-1.0.0.jar
```

## 🧪 Testes

```bash
mvn test
```

## 📝 Licença

MIT
