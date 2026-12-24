# FariasTech

Sistema interno de gestão para a **FariasTech**, assistência técnica especializada em TVs e eletrônicos. Centraliza o cadastro de clientes, cálculo e emissão de orçamentos, ordens de serviço (OS), histórico de status, pagamentos, indicadores financeiros e geração de documento A4 para impressão.

---

## Arquitetura e Tecnologias

```text
Frontend (React + Vite em JavaScript + MUI)  ──▶  API REST (Spring Boot 3 / Java 21)  ──▶  PostgreSQL (Neon)
```

### Backend (implementado parcialmente)
- **Java 21** e **Spring Boot 3.5.6**
- **Spring Web**, **Spring Data JPA** (`open-in-view: false`, `hibernate.ddl-auto: validate`)
- **Spring Security** + **OAuth2 JOSE (JWT HS256)** em cookie `HttpOnly` (`FT_TOKEN`)
- **Proteção CSRF** via `CookieCsrfTokenRepository` (`X-CSRF-TOKEN`)
- **BCrypt** (força 12) para hash de senhas
- **Flyway** para versionamento do schema no PostgreSQL
- **Bean Validation** e **Spring Boot Actuator** (`/actuator/health`)
- **JUnit 5** e **Mockito** (`spring-boot-starter-test`)

### Frontend (a implementar)
- **React + Vite** em **JavaScript** (sem TypeScript)
- **MUI (Material UI)** em modo escuro
- **React Router**, **Axios**, **React Hook Form**, **Zod**, **Recharts**, **Lucide**
- Identidade visual presente em `frontend/src/assets/brand/farias_tech.svg`

---

## Estrutura do Repositório

```text
.
├── README.md
├── PENDENCIAS.md
├── backend/
│   ├── .env.example
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/br/com/fariastech/
│       │   │   ├── FariasTechApplication.java
│       │   │   ├── controller/
│       │   │   │   ├── AuthController.java
│       │   │   │   ├── ClienteController.java
│       │   │   │   ├── Erros.java
│       │   │   │   └── OrcamentoController.java
│       │   │   ├── entity/
│       │   │   │   ├── Cliente.java
│       │   │   │   ├── Orcamento.java
│       │   │   │   ├── Peca.java
│       │   │   │   ├── StatusOs.java
│       │   │   │   └── Usuario.java
│       │   │   ├── repository/
│       │   │   └── service/
│       │   │       ├── CalculadoraOrcamento.java
│       │   │       └── OrcamentoService.java
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/
│       │           ├── V1__esquema_inicial.sql
│       │           └── V2__numero_orcamento.sql
│       └── test/java/br/com/fariastech/
│           └── RegrasTest.java
└── frontend/
    └── src/assets/brand/
        └── farias_tech.svg
```

---

## O que já está pronto vs. Pendente

### Implementado no backend atual
- **Banco de dados (Flyway `V1` e `V2`)**:
  - Tabelas: `usuarios`, `clientes`, `orcamentos`, `pecas_orcamento`, `ordens_servico`, `pagamentos`, `historico_status`, `anexos` e `configuracoes`.
  - Sequências `numero_orcamento_seq` e `numero_os_seq`.
  - Triggers no PostgreSQL (`orcamento_imutavel` e `pecas_imutaveis`) que impedem alterações ou exclusões em orçamentos com status `APROVADO` e suas peças.
- **Autenticação (`/api/auth`)**:
  - `GET /api/auth/csrf` — emite o token CSRF.
  - `POST /api/auth/login` — valida e-mail/senha com BCrypt e grava o cookie `FT_TOKEN` (`HttpOnly`, `Secure`, `SameSite=Strict`, validade de 8h).
  - `POST /api/auth/logout` — limpa o cookie `FT_TOKEN`.
  - `GET /api/auth/me` — retorna o e-mail do usuário autenticado.
  - Criação automática do primeiro usuário administrador na inicialização quando `usuarios` está vazia.
- **Clientes (`/api/clientes`)**:
  - Listagem paginada com busca por nome ou telefone (`GET /api/clientes?busca=&pagina=0`), consulta (`GET /api/clientes/{id}`), cadastro (`POST`), edição (`PUT`) e arquivamento lógico (`DELETE` preenchendo `arquivado_em`).
- **Orçamentos (`/api/orcamentos`)**:
  - Listagem paginada (`GET`), consulta (`GET /{id}`), criação (`POST`), edição (`PUT`), aprovação (`POST /{id}/aprovar` — cria a OS e o primeiro registro em `historico_status`) e recusa (`POST /{id}/recusar`).
- **Regras de cálculo e domínio**:
  - Valores monetários em `BigDecimal` com 2 casas decimais e `RoundingMode.HALF_UP`.
  - **Troca de LED**: 32" a 42" = R$ 200,00; 43" a 47" = R$ 250,00; 50" a 55" = R$ 300,00; acima de 55" = R$ 400,00; demais tamanhos exigem preenchimento manual.
  - **Placa**: 30% sobre o valor de referência da TV.
  - **Software**: faixa padrão de R$ 100,00 a R$ 160,00 (configurável por `SOFTWARE_MIN` / `SOFTWARE_MAX`).
  - **Edição manual**: sempre prevalece sobre o valor calculado.
  - **Total do orçamento**: `mão de obra + peças cobradas + frete + acréscimos - desconto`, separando custo, preço cobrado e margem das peças.
  - **Transições de OS (`StatusOs`)**: `APROVADO → EM_BANCADA → PRONTO → ENTREGUE`.
  - **Numeração única**: formato `ORC-AAAA-0001` e `FT-AAAA-0001` (fuso `America/Bahia`).

### Pendências previstas
Consulte [PENDENCIAS.md](PENDENCIAS.md) para o roteiro completo de conclusão (endpoints de OS, financeiro com pagamentos parciais, dashboard, histórico do cliente, configurações, anexos S3/R2, frontend React/MUI completo, impressão A4 em duas vias e guias de deploy).

---

## Pré-requisitos

- **Java 21** (JDK 21)
- **Maven 3.9+**
- **PostgreSQL** (recomendado: banco no **Neon** com SSL)
- **Node.js 20+** e **npm** (para a etapa do frontend)

---

## Configuração de Variáveis de Ambiente (Backend)

O arquivo de referência está em `backend/.env.example`. Defina as variáveis no seu ambiente antes de subir a aplicação (nunca versione segredos no repositório):

| Variável | Obrigatória | Descrição |
|---|---|---|
| `DATABASE_URL` | Sim | URL JDBC do PostgreSQL/Neon (ex.: `jdbc:postgresql://HOST/BANCO?sslmode=require`) |
| `DATABASE_USERNAME` | Sim | Usuário do banco |
| `DATABASE_PASSWORD` | Sim | Senha do banco |
| `JWT_SECRET` | Sim | Chave secreta HMAC-SHA256 com **32 bytes ou mais** |
| `ADMIN_NAME` | No 1º boot | Nome do administrador inicial (quando `usuarios` estiver vazia) |
| `ADMIN_EMAIL` | No 1º boot | E-mail do administrador inicial |
| `ADMIN_INITIAL_PASSWORD` | No 1º boot | Senha inicial do administrador (**12+ caracteres**) |
| `APP_FRONTEND_URL` | Opcional | URL do frontend para configuração de CORS |
| `SOFTWARE_MIN` | Opcional | Valor mínimo para atualização de software (padrão: `100`) |
| `SOFTWARE_MAX` | Opcional | Valor máximo para atualização de software (padrão: `160`) |

Exemplo de exportação no terminal (macOS/Linux):

```bash
export DATABASE_URL="jdbc:postgresql://SEU_HOST_NEON/neondb?sslmode=require"
export DATABASE_USERNAME="seu_usuario"
export DATABASE_PASSWORD="sua_senha"
export JWT_SECRET="defina-uma-chave-secreta-forte-com-pelo-menos-32-caracteres"
export ADMIN_NAME="Administrador"
export ADMIN_EMAIL="admin@fariastech.com.br"
export ADMIN_INITIAL_PASSWORD="SenhaForteCom12MaisCaracteres"
```

---

## Como Executar

### 1. Rodar os testes unitários do backend

Os testes atuais (`RegrasTest`) não dependem de banco de dados:

```bash
cd backend
mvn test
```

### 2. Subir o backend (com Flyway e Neon PostgreSQL)

Com as variáveis de ambiente configuradas:

```bash
cd backend
mvn spring-boot:run
```

Na primeira execução, o Flyway aplicará automaticamente as migrations `V1__esquema_inicial.sql` e `V2__numero_orcamento.sql`, o Hibernate validará o schema (`ddl-auto: validate`) e o `CommandLineRunner` criará o usuário administrador inicial caso ainda não exista nenhum usuário.

### 3. Verificar se a API está no ar

```bash
curl -i http://localhost:8080/actuator/health
```

### 4. Fluxo rápido de autenticação via `curl` (CSRF + Cookie HttpOnly)

1. Obter o cookie/token CSRF:
   ```bash
   curl -i -c cookies.txt http://localhost:8080/api/auth/csrf
   ```
2. Fazer login enviando o cabeçalho `X-CSRF-TOKEN` (usando o valor do token retornado no passo anterior):
   ```bash
   curl -i -b cookies.txt -c cookies.txt \
     -H "Content-Type: application/json" \
     -H "X-CSRF-TOKEN: SEU_TOKEN_CSRF" \
     -d '{"email":"admin@fariastech.com.br","senha":"SenhaForteCom12MaisCaracteres"}' \
     http://localhost:8080/api/auth/login
   ```
   > **Nota:** `AuthController` define o cookie `FT_TOKEN` com `.secure(true)`. Em testes locais via HTTP puro (`http://localhost`), ferramentas como `curl` podem não reenviar cookies marcados como `Secure`; em produção, utilize HTTPS (ex.: atrás de proxy TLS / Render / Railway + rewrite `/api` na Vercel).
3. Consultar o usuário autenticado:
   ```bash
   curl -i -b cookies.txt http://localhost:8080/api/auth/me
   ```

### 5. Frontend

Atualmente a pasta `frontend/` contém apenas a logo em `frontend/src/assets/brand/farias_tech.svg` (ainda não possui `package.json` nem código de interface). Consulte `PENDENCIAS.md` para a implementação do aplicativo React + Vite.

---

## Deploy (Frontend na Vercel + Backend no Render ou Railway)

Como a autenticação utiliza cookie `HttpOnly` com `SameSite=Strict` e `Secure`, o frontend na **Vercel** deve fazer proxy/rewrite das requisições `/api/*` para o backend hospedado no **Render** ou **Railway**, mantendo o mesmo domínio aos olhos do navegador.

### 1. Backend (Render ou Railway)
- **Root Directory**: `backend`
- **Build**: `mvn clean package -DskipTests`
- **Start**: `java -jar target/backend-0.1.0.jar`
- **Health Check**: `/actuator/health`
- **Variáveis de ambiente**: `DATABASE_URL` (Neon com `?sslmode=require`), `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET` (32+ bytes), `APP_FRONTEND_URL` (URL do seu app na Vercel, ex.: `https://fariastech.vercel.app`), `ADMIN_NAME`, `ADMIN_EMAIL` e `ADMIN_INITIAL_PASSWORD`.

### 2. Frontend (Vercel)
- **Root Directory**: `frontend`
- **Framework Preset**: Vite (`npm run build` → saída `dist`)
- **Variável de ambiente**: `VITE_API_URL=/api` (ou vazio para usar `/api` relativo ao domínio da Vercel)
- **`frontend/vercel.json`** (quando o projeto Vite for criado, configure o rewrite para o domínio real do backend e o fallback de SPA):

```json
{
  "rewrites": [
    {
      "source": "/api/:path*",
      "destination": "https://SEU-BACKEND.onrender.com/api/:path*"
    },
    {
      "source": "/(.*)",
      "destination": "/index.html"
    }
  ]
}
```

> **Importante:** Antes de publicar na Vercel, é necessário concluir a criação do app React + Vite em `frontend/` (atualmente existe apenas a logo em `frontend/src/assets/brand/farias_tech.svg`).

