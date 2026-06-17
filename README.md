# Sistema de Autenticação por Código — Arquitetura de Microserviços


---



**Fluxo completo:**
1. Usuário digita o e-mail → Frontend chama `POST /auth/request-code` no ms_user
2. ms_user gera código de 6 dígitos, salva em cache e publica mensagem no RabbitMQ
3. ms_email consome a mensagem e envia o e-mail via Gmail SMTP
4. Usuário digita o código → Frontend chama `POST /auth/verify-code`
5. ms_user valida o código e retorna um JWT
6. Frontend armazena o JWT e redireciona para cadastro de nome/cargo
7. Usuário preenche nome e cargo → chamada autenticada para `POST /users/update-profile`
8. Dashboard usa o JWT para acessar endpoints protegidos

---

## Pré-requisitos

| Ferramenta | Versão mínima | Link |
|---|---|---|
| JDK | 17 | https://adoptium.net |
| Maven Wrapper | incluso no projeto | — |
| Node.js | 18+ | https://nodejs.org |
| MySQL | 8.0 | https://dev.mysql.com |
| Conta CloudAMQP | plano gratuito | https://www.cloudamqp.com |
| Conta Gmail | com senha de app | https://myaccount.google.com/apppasswords |

---

## Configuração dos Bancos de Dados

Crie dois bancos no MySQL:

```sql
CREATE DATABASE ms_user;
CREATE DATABASE ms_email;
```

O Hibernate cria as tabelas automaticamente (`ddl-auto=update`). Após subir o ms_user pela primeira vez, insira as roles manualmente:

```sql
USE ms_user;
INSERT INTO roles (id, name) VALUES (1, 'ROLE_ADMINISTRATOR');
INSERT INTO roles (id, name) VALUES (2, 'ROLE_CUSTOMER');
```

---
## Configuração do CloudAMQP (RabbitMQ na nuvem)

O CloudAMQP oferece um plano gratuito suficiente para este projeto.

**Passo a passo:**

1. Acesse https://www.cloudamqp.com e clique em **Sign Up** (pode usar login com GitHub ou Google)
2. Após logar, clique em **Create New Instance**
3. Preencha:
    - **Name:** qualquer nome (ex: `ms-projeto`)
    - **Plan:** selecione **Little Lemur (Free)**
    - **Region:** escolha a mais próxima (ex: `AWS / sa-east-1 São Paulo`)
4. Clique em **Create Instance**
5. Na lista de instâncias, clique no nome da instância criada
6. Na página de detalhes, copie a **AMQP URL** — ela tem o formato:
```
   amqps://usuario:senha@host.cloudamqp.com/vhost
```
7. Cole essa URL no `application.properties` de **ambos** os serviços:
```properties
   spring.rabbitmq.addresses=amqps://usuario:senha@host.cloudamqp.com/vhost
```

> A mesma URL deve ser usada no `ms_user` e no `ms_email`, pois eles compartilham a mesma fila.
 
---

## Configuração da Senha de App do Gmail

O Gmail não permite usar sua senha normal em aplicações. É necessário gerar uma **Senha de App** específica.

**Pré-requisito:** a conta Gmail precisa ter a **verificação em duas etapas ativada**.

**Passo a passo:**

1. Acesse https://myaccount.google.com
2. No menu lateral, clique em **Segurança**
3. Em "Como você faz login no Google", clique em **Verificação em duas etapas** e ative caso ainda não esteja
4. Após ativar, volte em **Segurança** e clique em **Senhas de app** (pode aparecer no final da seção ou pesquise "Senhas de app" na barra de busca da conta)
5. Em "Selecionar app", escolha **Outro (nome personalizado)** e digite `ms_email`
6. Clique em **Gerar**
7. Uma senha de 16 caracteres será exibida (formato `xxxx xxxx xxxx xxxx`) — **copie agora**, ela não será mostrada novamente
8. Use essa senha no `application.properties` do ms_email **sem espaços**:
```properties
   spring.mail.username=seuemail@gmail.com
   spring.mail.password=xxxxxxxxxxxxxxxx
```

> Se a opção "Senhas de app" não aparecer, acesse diretamente: https://myaccount.google.com/apppasswords
 
---

## Variáveis de Ambiente / application.properties

### ms_user — `ms_user/src/main/resources/application.properties`

```properties
server.port=8081
spring.datasource.url=jdbc:mysql://localhost:3306/ms_user?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=SEU_USUARIO_MYSQL
spring.datasource.password=SUA_SENHA_MYSQL
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

spring.rabbitmq.addresses=amqps://USUARIO:SENHA@HOST.cloudamqp.com/VHOST

broker.queue.email.name=default.email

api.security.token.secret=SEU_SECRET_JWT
```

### ms_email — `ms_email/src/main/resources/application.properties`

```properties
server.port=8082
spring.datasource.url=jdbc:mysql://localhost:3306/ms_email?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=SEU_USUARIO_MYSQL
spring.datasource.password=SUA_SENHA_MYSQL
spring.jpa.hibernate.ddl-auto=update

spring.rabbitmq.addresses=amqps://USUARIO:SENHA@HOST.cloudamqp.com/VHOST

broker.queue.email.name=default.email

spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=SEU_EMAIL@gmail.com
spring.mail.password=SENHA_DE_APP_GMAIL
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

---

## Como Executar

### 1. ms_user (User Service)

```powershell
cd ms_user
./mvnw spring-boot:run
```

Aguarde a mensagem `Started UsersApplication` antes de continuar.

### 2. ms_email (Email Service)

```powershell
cd ms_email
./mvnw spring-boot:run
```

### 3. Frontend (Node.js)

```powershell
cd frontend
npm install
node server.js
```

Acesse: **http://localhost:3000**

---

## Script de Inicialização (Windows)

Salve como `iniciar.ps1` na raiz do projeto e execute com `./iniciar.ps1`:

```powershell
# iniciar.ps1
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\ms_user'; ./mvnw spring-boot:run"
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\ms_email'; ./mvnw spring-boot:run"

Write-Host "Aguardando os serviços Java iniciarem (15 segundos)..."
Start-Sleep -Seconds 15

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\frontend'; node server.js"

Write-Host "Todos os serviços foram iniciados!"
Write-Host "Acesse: http://localhost:3000"
```

---

## Endpoints Principais

### ms_user (porta 8081)

| Método | Rota | Auth | Descrição |
|---|---|---|---|
| POST | `/auth/request-code` | Não | Solicita código por e-mail |
| POST | `/auth/verify-code` | Não | Valida código e retorna JWT |
| POST | `/users/update-profile` | JWT | Atualiza nome e cargo |
| GET | `/users/me` | JWT | Retorna dados do perfil |
| GET | `/users/test/customer` | JWT (CUSTOMER) | Endpoint de teste protegido |

### Frontend (porta 3000)

| Rota | Descrição |
|---|---|
| `GET /` | Página inicial — inserir e-mail |
| `GET /verify` | Inserir código recebido |
| `GET /register` | Cadastro de nome e cargo |
| `GET /dashboard` | Dashboard autenticado |
| `GET /api/protected` | Proxy para `/users/test/customer` |

---

## Fluxo de Telas

```
[index.html]        [verify.html]       [register.html]     [dashboard.html]
  Digite e-mail  →   Digite código   →   Nome + Cargo    →   Dashboard
  POST /send-code    POST /verify-code   POST /register      GET /api/protected
                         ↓ JWT                                GET /users/me
                     sessionStorage
```

---

## .gitignore

```gitignore
# Java / Maven
target/
*.class
*.jar
*.war

# Node
node_modules/
npm-debug.log

# IDE
.idea/
.vscode/
*.iml

# Ambiente
application-local.properties
.env

# OS
.DS_Store
Thumbs.db
```

---

