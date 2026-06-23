# Clinic SaaS — Sistema de Gestão para Clínicas Estéticas

Plataforma SaaS completa para gestão de clínicas estéticas. Desenvolvida com React, TypeScript, Vite e Supabase.

---

## Funcionalidades

### Dashboard
- Visão geral em tempo real com cards de estatísticas (total de pacientes, agendamentos do dia, confirmados, cancelados)
- Contagem de novos pacientes no mês e total de agendamentos mensais
- Dados filtrados automaticamente pela clínica do usuário logado

### Pacientes
- Cadastro completo: nome, CPF, telefone, WhatsApp, e-mail, data de nascimento, observações e foto
- Listagem com busca por nome, e-mail, telefone ou CPF
- Edição de dados e inativação de pacientes (exclusão lógica via campo `active`)
- Exclusão permanente restrita ao perfil `admin`
- Modal de detalhes com todas as informações do paciente

### Agendamentos
- Criação de agendamentos vinculados a paciente e profissional
- Campos: data, horário, duração, serviço e observações
- Status: `agendado`, `confirmado`, `concluído`, `cancelado`, `não compareceu`
- Restrições de horário: 06h–22h, duração entre 1 e 480 minutos
- Filtro por data e status

### WhatsApp
- Log de mensagens enviadas e recebidas por clínica
- Visualização de direção (entrada/saída), status de entrega e número do paciente
- Base para integração com API do WhatsApp Business

### Configurações
- **Clínica** (somente admin): nome, telefone, e-mail, endereço e logo
- **Horários** (somente admin): configuração de horários de atendimento
- **Profissionais** (somente admin): cadastro com especialidade, bio, cor de identificação e vínculo com perfil de usuário
- **Minha Conta** (todos os perfis): nome, telefone e foto de perfil

### Autenticação
- Cadastro com nome completo, e-mail e senha
- Login e recuperação de senha por e-mail
- Sessão persistente via Supabase Auth

### Controle de Acesso (RBAC)

| Permissão | Admin | Profissional | Recepcionista |
|---|:---:|:---:|:---:|
| Ver Dashboard | ✓ | ✓ | ✓ |
| Gerenciar Pacientes | ✓ | ✓ | ✓ |
| Gerenciar Agendamentos | ✓ | ✓ | ✓ |
| Ver WhatsApp | ✓ | ✓ | ✓ |
| Excluir registros permanentemente | ✓ | — | — |
| Gerenciar Profissionais | ✓ | — | — |
| Configurações da Clínica e Horários | ✓ | — | — |

### Segurança
- Row Level Security (RLS) em todas as tabelas — cada clínica acessa somente seus próprios dados
- Trigger de prevenção de escalonamento de privilégios (usuário não pode alterar seu próprio `role` ou `clinic_id`)
- Audit log imutável: alterações em pacientes, agendamentos e perfis são registradas automaticamente
- Isolamento multi-tenant via função `get_user_clinic_id()` com `SECURITY DEFINER`

---

## Stack Tecnológica

- **Frontend**: React 18 + TypeScript + Vite
- **UI**: Tailwind CSS + shadcn/ui + Lucide React
- **Backend/Banco de Dados**: Supabase (PostgreSQL + Auth + RLS)
- **Formulários**: React Hook Form + Zod
- **Roteamento**: React Router v7
- **Estado**: TanStack Query + Context API

---

## Pré-requisitos

Antes de começar, instale:

- [Node.js](https://nodejs.org/) v18 ou superior
- npm v9 ou superior (incluso no Node.js)
- Uma conta gratuita no [Supabase](https://supabase.com)

---

## Como Rodar Localmente

### 1. Extraia o projeto

Descompacte o `.zip` baixado do GitHub em uma pasta de sua escolha e entre na pasta:

```bash
unzip clinic-saas.zip
cd clinic-saas
```

### 2. Instale as dependências

```bash
npm install
```

### 3. Configure o Supabase

#### 3.1. Crie um projeto no Supabase

1. Acesse [supabase.com](https://supabase.com) e faça login
2. Clique em **New Project**
3. Defina nome do projeto, senha do banco de dados e região
4. Aguarde o projeto ser criado (cerca de 1 minuto)

#### 3.2. Execute as migrations

As migrations estão na pasta `supabase/migrations/`. Execute-as **em ordem** no SQL Editor do Supabase:

1. No painel do seu projeto Supabase, acesse **SQL Editor**
2. Clique em **New Query**
3. Copie e cole o conteúdo de cada arquivo abaixo, executando um por vez, na ordem indicada:

| Ordem | Arquivo |
|---|---|
| 1 | `supabase/migrations/20260520153647_create_clinic_saas_schema.sql` |
| 2 | `supabase/migrations/20260520155719_fix_handle_new_user_trigger.sql` |
| 3 | `supabase/migrations/20260523143105_security_hardening.sql` |

Para cada arquivo: cole o conteúdo no editor e clique em **Run**.

#### 3.3. Obtenha as chaves da API

1. No painel do Supabase, vá em **Project Settings → API**
2. Copie os dois valores:
   - **Project URL** — ex: `https://xyzabc.supabase.co`
   - **anon public** — chave pública que começa com `eyJ...`

### 4. Configure as variáveis de ambiente

Na raiz do projeto, crie um arquivo chamado `.env` com o seguinte conteúdo, substituindo pelos valores copiados no passo anterior:

```env
VITE_SUPABASE_URL=https://SEU_PROJETO.supabase.co
VITE_SUPABASE_ANON_KEY=SUA_CHAVE_ANON_AQUI
```

> Nunca compartilhe o arquivo `.env` publicamente. Ele está no `.gitignore` por padrão.

### 5. Inicie o servidor de desenvolvimento

```bash
npm run dev
```

Abra [http://localhost:5173](http://localhost:5173) no navegador.

### 6. Crie sua primeira conta

1. Acesse a rota `/register`
2. Preencha nome completo, e-mail e senha
3. Ao registrar, uma clínica é criada automaticamente e seu perfil recebe o papel `admin`
4. Faça login em `/login` com as mesmas credenciais

---

## Scripts Disponíveis

| Comando | Descrição |
|---|---|
| `npm run dev` | Inicia o servidor de desenvolvimento em `localhost:5173` |
| `npm run build` | Gera o build de produção na pasta `dist/` |
| `npm run preview` | Visualiza o build de produção localmente |
| `npm run typecheck` | Verifica erros de TypeScript sem compilar |
| `npm run lint` | Executa o ESLint |

---

## Variáveis de Ambiente

| Variável | Obrigatória | Descrição |
|---|:---:|---|
| `VITE_SUPABASE_URL` | Sim | URL do seu projeto Supabase |
| `VITE_SUPABASE_ANON_KEY` | Sim | Chave pública (anon) do Supabase |

---

## Estrutura de Pastas

```
src/
├── components/
│   ├── layout/         # Header e Sidebar da aplicação
│   └── ui/             # Componentes reutilizáveis (shadcn/ui + customizados)
├── contexts/
│   └── AuthContext.tsx # Estado de autenticação, perfil e clínica
├── hooks/              # Hooks customizados (use-toast)
├── layouts/
│   ├── AppLayout.tsx   # Layout para rotas autenticadas
│   └── AuthLayout.tsx  # Layout para páginas de autenticação
├── lib/
│   ├── rbac.ts         # Helpers de controle de acesso por papel (RBAC)
│   ├── supabase.ts     # Cliente Supabase singleton
│   └── utils.ts        # Funções utilitárias (formatação de data, telefone, etc.)
├── pages/
│   ├── appointments/   # Agendamentos (listagem e modal)
│   ├── auth/           # Login, Cadastro, Recuperação de senha
│   ├── patients/       # Pacientes (listagem, modal de edição e detalhe)
│   ├── settings/       # Configurações (clínica, horários, profissionais, conta)
│   └── whatsapp/       # Histórico de mensagens WhatsApp
├── types/
│   └── index.ts        # Tipos TypeScript globais
supabase/
└── migrations/         # Scripts SQL para criação do schema (executar em ordem)
```

---

## Banco de Dados

### Tabelas

| Tabela | Descrição |
|---|---|
| `clinics` | Dados da clínica — raiz do modelo multi-tenant |
| `profiles` | Extensão de `auth.users` com papel (`role`) e vínculo à clínica |
| `patients` | Pacientes cadastrados, isolados por clínica |
| `professionals` | Profissionais da clínica com especialidade e agenda |
| `appointments` | Agendamentos vinculando paciente e profissional |
| `messages` | Histórico de mensagens WhatsApp por clínica |
| `reminders` | Lembretes automáticos associados a agendamentos |
| `clinic_settings` | Configurações por clínica em formato chave/valor |
| `audit_logs` | Registro imutável de alterações (leitura somente para admins) |

### Papéis de Usuário

- **admin**: acesso total, incluindo configurações da clínica, gestão de profissionais e exclusão permanente de registros
- **professional**: acesso a pacientes e agendamentos, sem acesso às configurações
- **receptionist**: acesso a pacientes e agendamentos, sem permissão para excluir registros

---

## Problemas Comuns

**Erro ao registrar: "Database error saving new user"**
As migrations precisam ser executadas na ordem correta. Certifique-se de que os três arquivos SQL foram aplicados com sucesso no SQL Editor do Supabase.

**Página em branco após o login**
Verifique se o arquivo `.env` existe na raiz do projeto e se os valores de `VITE_SUPABASE_URL` e `VITE_SUPABASE_ANON_KEY` estão corretos, sem espaços extras ou aspas.

**Dados não aparecem após o cadastro**
O perfil precisa ter um `clinic_id` associado, o que é feito automaticamente no fluxo de registro. Se o problema persistir, verifique se todas as migrations foram aplicadas e se não há erros no console do navegador (F12 → Console).

**Erro "relation does not exist" no Supabase**
As tabelas não foram criadas. Execute a migration `20260520153647_create_clinic_saas_schema.sql` primeiro e depois as demais na ordem.
