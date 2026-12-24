# FariasTech

Sistema interno de gestão para a **FariasTech**, assistência técnica especializada em TVs e eletrônicos. Centraliza o cadastro de clientes, cálculo e emissão de orçamentos, ordens de serviço (OS), histórico de status, pagamentos, indicadores financeiros e geração de documento A4 para impressão.

---

## Arquitetura e Tecnologias

```text
Frontend (React + Vite em JavaScript + MUI)  ──▶  API REST (Spring Boot 3 / Java 21)  ──▶  PostgreSQL (Neon)
```

### Backend
- **Java 21** e **Spring Boot 3.5.6**
- **Spring Web**, **Spring Data JPA** (`open-in-view: false`, `hibernate.ddl-auto: validate`)
- **Spring Security** + **OAuth2 JOSE (JWT HS256)** em cookie `HttpOnly`, `Secure` e `SameSite=Strict` (`FT_TOKEN`)
- **Proteção CSRF** via `CookieCsrfTokenRepository` (`X-CSRF-TOKEN`)
- **Rate limit de login** por IP (`LoginRateLimiter`, bloqueio temporário com HTTP `429`)
- **BCrypt** (força 12) para hash de senhas
- **Flyway** para versionamento do schema no PostgreSQL
- **Bean Validation** + `@RestControllerAdvice` (`Erros`) e **Spring Boot Actuator** (`/actuator/health`)
- **JUnit 5** e **Mockito** (`spring-boot-starter-test`)

### Frontend
- **React 18 + Vite** em **JavaScript** (sem TypeScript)
- **MUI (Material UI)** em modo escuro
- **React Router**, **Axios** (com envio automático do token CSRF), **Lucide**
- Identidade visual em `frontend/src/assets/brand/farias_tech.svg`
- Páginas implementadas: Login, Clientes e Orçamentos (`frontend/vercel.json` com rewrite `/api/*` e fallback SPA)

---

## Estrutura do Repositório

```text
.
├── README.md
├── PENDENCIAS.md
├── docker-compose.yml
├── backend/
│   ├── .dockerignore
│   ├── .env.example
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/br/com/fariastech/
│       │   │   ├── FariasTechApplication.java
│       │   │   ├── controller/
│       │   │   ├── entity/
│       │   │   ├── repository/
│       │   │   ├── security/
│       │   │   └── service/
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-prod.yml
│       │       ├── application-local.yml.example
│       │       └── db/migration/
│       │           ├── V1__esquema_inicial.sql
│       │           └── V2__numero_orcamento.sql
│       └── test/java/br/com/fariastech/
│           ├── RegrasTest.java
│           └── SegurancaEErrosTest.java
└── frontend/
    ├── .env.example
    ├── index.html
    ├── package.json
    ├── vercel.json
    ├── vite.config.js
    └── src/
        ├── api.js
        ├── main.jsx
        ├── assets/brand/farias_tech.svg
        └── pages/
            ├── Clientes.jsx
            └── Orcamentos.jsx
```

---

## Pré-requisitos

- **Java 21** (JDK 21)
- **Maven 3.9+**
- **PostgreSQL 16+** (local via Docker Compose ou branch de desenvolvimento no **Neon**)
- **Node.js 20+** e **npm**

---

## Variáveis de Ambiente

### Backend (`backend/.env.example`)

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Recomendado em prod | — | Use `prod` em produção (desativa `show-sql` e stack traces, configura pool pequeno para o Neon). Nunca use `local` em produção. |
| `PORT` | Não | `8080` | Porta HTTP do servidor (Render/Railway definem automaticamente). |
| `DATABASE_URL` | Sim | — | URL JDBC do PostgreSQL/Neon com SSL: `jdbc:postgresql://HOST/BANCO?sslmode=require` |
| `DATABASE_USERNAME` | Sim | — | Usuário do banco PostgreSQL |
| `DATABASE_PASSWORD` | Sim | — | Senha do banco PostgreSQL |
| `JWT_SECRET` | Sim | — | Chave secreta HMAC-SHA256 com **32 bytes ou mais** |
| `ADMIN_NAME` | No 1º boot | — | Nome do administrador inicial (quando `usuarios` estiver vazia) |
| `ADMIN_EMAIL` | No 1º boot | — | E-mail do administrador inicial |
| `ADMIN_INITIAL_PASSWORD` | No 1º boot | — | Senha inicial do administrador (**12+ caracteres**) |
| `APP_FRONTEND_URL` | Opcional | — | Origens permitidas no CORS separadas por vírgula (ex.: `https://fariastech.vercel.app`). Nunca use `*`. |
| `SOFTWARE_MIN` | Opcional | `100` | Valor mínimo para atualização de software |
| `SOFTWARE_MAX` | Opcional | `160` | Valor máximo para atualização de software |

### Frontend (`frontend/.env.example`)

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `VITE_API_URL` | Não | `/api` | Base URL da API. Em produção na Vercel, mantenha `/api` para usar o rewrite do `vercel.json` (mesma origem para cookie `SameSite=Strict`). |

---

## Execução Local

### 1. Subir PostgreSQL local com Docker Compose (ou usar branch dev do Neon)

```bash
docker compose up -d
```

> Caso prefira usar uma branch de desenvolvimento no Neon, pule o `docker compose` e informe `DATABASE_URL`, `DATABASE_USERNAME` e `DATABASE_PASSWORD` no seu ambiente ou no arquivo local.

### 2. Configurar perfil local (não versionado)

Copie o exemplo para criar o arquivo local (ignorado pelo Git):

```bash
cp backend/src/main/resources/application-local.yml.example backend/src/main/resources/application-local.yml
```

Ajuste os valores se necessário (não reutilize segredos de produção).

### 3. Rodar testes e subir o backend

```bash
cd backend
mvn test
mvn spring-boot:run -Plocal -Dspring-boot.run.profiles=local
```

> O H2 e `application-local.yml` foram restritos ao perfil Maven `local` (`-Plocal`) e não entram no pacote de produção (`mvn package`).

### 4. Subir o frontend

```bash
cd frontend
npm install
npm run dev
```

Acesse `http://localhost:5173`. O `vite.config.js` redireciona `/api` para `http://localhost:8080`.

> **Nota sobre cookie `Secure` em desenvolvimento local:** `AuthController` grava o cookie `FT_TOKEN` com `HttpOnly`, `Secure` e `SameSite=Strict`. Navegadores modernos costumam aceitar cookies `Secure` em `http://localhost`, mas ferramentas como `curl` em HTTP puro não reenviam cookies `Secure`. Em produção, toda comunicação passa por HTTPS.

---

## Passo a Passo de Deploy em Produção

A autenticação usa cookie `HttpOnly` com `SameSite=Strict` e `Secure`. Por isso, o frontend na **Vercel** faz rewrite de `/api/*` para o backend no **Render** ou **Railway**, mantendo tudo sob o mesmo domínio para o navegador.

### Passo 1: Banco de Dados no Neon PostgreSQL
1. Crie um projeto e banco de dados no [Neon](https://neon.tech).
2. Copie o host, nome do banco, usuário e senha e monte a URL JDBC com SSL obrigatório:
   ```text
   jdbc:postgresql://SEU-HOST.neon.tech/neondb?sslmode=require
   ```
3. Ao subir o backend pela primeira vez, o Flyway aplicará automaticamente `V1__esquema_inicial.sql` e `V2__numero_orcamento.sql`.

### Passo 2: Backend no Render ou Railway

#### Opção A — Deploy via Docker (`backend/Dockerfile`)
- **Root Directory**: `backend`
- **Dockerfile Path**: `Dockerfile` (já utiliza build multi-stage com Java 21, perfil padrão `prod`, usuário não-root e `HEALTHCHECK` em `/actuator/health`; o `.dockerignore` exclui `application-local*`).
- **Health Check Path**: `/actuator/health`

#### Opção B — Deploy nativo (Maven / Java 21)
- **Root Directory**: `backend`
- **Build Command**: `mvn clean package -DskipTests`
- **Start Command**: `java -Dspring.profiles.active=prod -jar target/backend-0.1.0.jar`
- **Health Check Path**: `/actuator/health`

#### Variáveis de ambiente obrigatórias no Render/Railway
- `SPRING_PROFILES_ACTIVE=prod`
- `DATABASE_URL=jdbc:postgresql://SEU-HOST.neon.tech/neondb?sslmode=require`
- `DATABASE_USERNAME=...`
- `DATABASE_PASSWORD=...`
- `JWT_SECRET=...` (chave aleatória forte com 32+ caracteres)
- `ADMIN_NAME=...`
- `ADMIN_EMAIL=...`
- `ADMIN_INITIAL_PASSWORD=...` (12+ caracteres)
- `APP_FRONTEND_URL=https://seu-dominio.vercel.app` (opcional; sem `*`)

Valide após o deploy:
```bash
curl -i https://SEU-BACKEND.onrender.com/actuator/health
```

### Passo 3: Frontend na Vercel
1. Edite `frontend/vercel.json` substituindo `https://SEU-BACKEND.onrender.com` pela URL HTTPS real do backend no Render ou Railway:
   ```json
   {
     "rewrites": [
       {
         "source": "/api/:path*",
         "destination": "https://SEU-BACKEND-REAL.onrender.com/api/:path*"
       },
       {
         "source": "/(.*)",
         "destination": "/index.html"
       }
     ]
   }
   ```
2. Na Vercel, importe o repositório com:
   - **Root Directory**: `frontend`
   - **Framework Preset**: Vite
   - **Build Command**: `npm run build`
   - **Output Directory**: `dist`
   - **Variável de ambiente**: `VITE_API_URL=/api`
3. Faça o deploy e teste login, cadastro de cliente, criação/aprovação de orçamento e logout em `https://seu-app.vercel.app`.
