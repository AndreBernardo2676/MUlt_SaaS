# Cortex Digital · Backend · Guia de Execução

Plataforma SaaS Multi-Tenant Multi-Nicho.
Backend: **Java 17 · Spring Boot 3.3.5 · PostgreSQL 15 · Flyway · JWT**

---

## 1. Requisitos

- Java 17+
- Maven 3.9+
- PostgreSQL 15+ (local ou via Docker)
- (Opcional) Docker + Docker Compose

---

## 2. Execução via Docker Compose (recomendado)

```bash
# 1. clone o repositório e entre na pasta
cd cortex-digital/

# 2. crie um .env a partir do template
cp .env.example .env

# 3. (opcional) edite valores em .env (DB_PASSWORD, JWT_SECRET, etc.)

# 4. suba os serviços
docker compose up -d --build

# 5. acompanhe logs
docker compose logs -f api
```

A API estará disponível em **http://localhost:8080**.
Swagger UI: **http://localhost:8080/swagger-ui.html**.

Para parar:
```bash
docker compose down            # mantém volumes (dados preservados)
docker compose down -v         # apaga dados (zera o banco)
```

---

## 3. Execução local (sem Docker)

### 3.1 Subir Postgres

```bash
# qualquer Postgres 15+ local, garantindo criação do banco:
createdb cortexdigital
```

### 3.2 Configurar variáveis (`.env` ou shell)

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=cortexdigital
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export JWT_SECRET="mySuperSecretKeyForJwtTokenGenerationThatIsAtLeast256BitsLong!!"
```

### 3.3 Build e run

```bash
cd backend
mvn clean package -DskipTests
java -jar target/church-manager-api-1.0.0.jar
```

Ou em modo dev com hot-reload:
```bash
cd backend
mvn spring-boot:run
```

---

## 4. Credenciais Seed (criadas pela migration V006)

| Item | Valor |
|---|---|
| Tenant ID | `00000000-0000-0000-0000-000000000001` |
| Tenant slug | `clinica-demo` |
| Tenant nome | Clínica Demo Cortex |
| BusinessType | `CLINIC` |
| Plan | `pro` |
| Admin email | `admin@cortex.com` |
| Admin senha | `Cortex@2026!` |
| Role | `ADMIN` |

Login:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@cortex.com","password":"Cortex@2026!"}'
```

A resposta contém `accessToken` e `refreshToken`. O JWT inclui `tenantId` e `businessType`.

---

## 5. Endpoints Principais

| Método | Endpoint | Descrição |
|---|---|---|
| POST | `/api/auth/register` | Registrar novo tenant + admin (campo `tenantName` ou legado `churchName` + `businessType` opcional) |
| POST | `/api/auth/login` | Login (retorna access + refresh tokens) |
| POST | `/api/auth/refresh` | Renovar access token |
| GET  | `/api/auth/me` | Perfil do usuário autenticado (inclui `tenantId`, `businessType`) |
| GET  | `/api/tenants/me` | Dados do tenant atual |
| PUT  | `/api/tenants/me` | Atualizar dados do tenant (ADMIN) |
| GET  | `/api/customers` | Listar clientes (multi-nicho) |
| POST | `/api/customers` | Criar cliente (com `customData` JSONB) |
| GET  | `/api/financial/transactions/dashboard` | Dashboard financeiro |

Legacy preservado (mesma engine): `/api/members/**`, `/api/small-groups/**`, `/api/ministries/**`, `/api/events/**`, `/api/financial/categories/**`.

---

## 6. Estrutura do BusinessType

| Valor | Default | Nicho |
|---|---|---|
| `CLINIC` | | Clínica de estética / dermatologia |
| `WORKSHOP` | | Oficina mecânica |
| `BARBERSHOP` | | Barbearia |
| `BEAUTY_SALON` | | Salão de beleza |
| `PETSHOP` | | Pet shop / banho-e-tosa |
| `MEDICAL_OFFICE` | | Consultório médico/odonto |
| `COMMERCIAL` | ✅ default | Comércio genérico |

O frontend usa `businessType` (vindo do JWT ou de `/api/auth/me`) para renderizar módulos específicos.

---

## 7. Exemplo de `customData` por Nicho

CLINIC:
```json
{ "procedimento": "Botox", "alergias": "Nenhuma", "convenio": "Unimed" }
```

WORKSHOP:
```json
{ "placa": "ABC1234", "modelo": "Gol", "ano": 2022, "marca": "VW" }
```

PETSHOP:
```json
{ "petNome": "Thor", "raca": "Labrador", "idade": 4, "porte": "grande" }
```

Buscas em JSONB:
```sql
SELECT * FROM customers WHERE custom_data @> '{"placa":"ABC1234"}';
```

---

## 8. Flyway · Migrations

Localização: `backend/src/main/resources/db/migration/`

| Arquivo | Descrição |
|---|---|
| V001 | Schema baseline (skip em DBs já existentes via baseline-on-migrate=true) |
| V002 | Adiciona `tenants.business_type` |
| V003 | Renomeia `church_id` → `tenant_id` em 9 tabelas |
| V004 | Renomeia tabela `members` → `customers` |
| V005 | Adiciona `customers.custom_data JSONB` + GIN index |
| V006 | Seed `clinica-demo` + admin + categorias |

Em dev:
```bash
mvn flyway:info     # estado atual
mvn flyway:migrate  # aplicar pendentes
mvn flyway:repair   # corrigir checksums (apenas se necessário)
```

---

## 9. Testes

```bash
cd backend
mvn test
```

Os 121 testes existentes continuam verdes (H2 em memória).
Testes específicos de JSONB para customData rodarão em Fase 2 com TestContainers (Postgres real).

---

## 10. Observações de Produção (VPS Linux)

1. **Nunca** use a senha BCrypt do admin seed (`Cortex@2026!`) em produção. Faça login uma vez e altere via `PUT /api/auth/profile` (a definir) ou diretamente no DB.
2. Defina `JWT_SECRET` com pelo menos 256 bits aleatórios (`openssl rand -base64 64`).
3. Para HTTPS, coloque um Nginx ou Caddy na frente. A app escuta em HTTP 8080.
4. Configure `CORS_ORIGINS` com o domínio real do frontend.
5. Backups regulares do volume `postgres_data` (no compose) ou do banco gerenciado.
