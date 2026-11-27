# TaskApp

Aplicação web Java simples para gerenciar uma lista de tarefas (To-Do). Cada tarefa possui uma descrição, um estado de conclusão e a data de criação. A aplicação será executada no Apache Tomcat 10 e armazenará as tarefas no MySQL usando um pool de conexões JDBC configurado no contexto da aplicação.

## Infraestrutura

- **Sistema operacional:** Linux
- **Servidor de aplicação:** Apache Tomcat 10
- **Banco de dados:** MySQL
- **Controle de versão:** Git, com repositório hospedado no GitHub
- **Gerenciamento do serviço:** `systemctl`

## Banco de dados

Execute `script.sql` no MySQL (`sudo mysql -u root < script.sql`) para criar o banco `task_db`, o usuário da aplicação e as tabelas `autenticacaoMais` (controle de sessão) e `tarefas`. O script é idempotente. O arquivo `src/main/webapp/META-INF/context.xml` define o recurso JDBC `jdbc/TaskDB` que usa essas credenciais.

Usuário de demonstração criado pelo script: **administrador / mais!** — troque a senha antes de qualquer uso real (veja *Gerar hash de senha*).

## Requisitos de negócio — Controle de Sessão em Login

Baseado nas aulas *Controle de Sessão em LOGIN* e *Disponibilidade*:

| # | Requisito | Onde está |
|---|-----------|-----------|
| 1 | No início não há valor válido no token de autenticação (`tokenVigente = ''`) | `script.sql` |
| 2 | `index.jsp` compõe o formulário de login (USER / PASSWORD / *ENTRAR NO SISTEMA COM SESSÃO*) | `index.jsp` |
| 3 | `login.jsp` sem usuário/senha, ou com credenciais incorretas, informa *TOKEN NÃO ENCONTRADO. ASSINE OU ATUALIZE O PLANO...* | `login.jsp`, `SessionControl.autenticar` |
| 4 | Com credenciais corretas, `login.jsp` grava no banco o ID da sessão como token vigente e expande o acesso | `SessionControl.autenticar` |
| 5 | `autorizo.jsp` e demais páginas averiguam se o token foi atualizado — **consultando o banco**, não só a sessão (slide 13) | `guard.jspf`, `SessionControl.usuarioAutorizado` |
| 6 | Se a averiguação for incondizente, o token é invalidado e o usuário volta a `index.jsp` | `SessionControl.encerrar` |
| 7 | Senha e usuário não ficam como variável de sessão; só o token circula (slide 29) | sessão guarda apenas `autorizacao` |
| 8 | Páginas sem cache (`no-cache, no-store, must-revalidate`) | `SessionControl.cabecalhosSeguros` |

### Fluxo

```
index.jsp ──► login.jsp ──► autorizo.jsp e mais (tarefas.jsp, ...)
   ▲            │  ▲             │
   │            └──┘ (falha)     │ token incondizente → invalida
   └─────────────────────────────┘
```

### Banco: `autenticacaoMais`

| Coluna | Descrição |
|--------|-----------|
| `tokenVigente` | ID da sessão HTTP autorizada (`''` = sem token) |
| `usuario` | login (único) |
| `senha` | hash PBKDF2 com salt (não MD5, não texto puro) |
| `sessaoUltima` | última sessão autorizada |
| `dataHoraUltimaAutorizacao` | renovada a cada página protegida; base da expiração por inatividade |

### Comportamentos importantes

- **Sessão única por usuário:** um novo login troca o `tokenVigente`; a sessão anterior falha na averiguação e é encerrada.
- **Voltar ao `index.jsp` exige novo login:** conforme o molde do PDF, uma sessão autorizada que abre `index.jsp` passa por `login.jsp`, que a revoga.
- **Expiração:** 30 minutos de inatividade (`web.xml` e `SessionControl.TIMEOUT_MINUTES`; mantenha os dois iguais).
- **Falha de banco = acesso negado.**
- **Tarefas por usuário:** cada usuário só vê e altera as próprias tarefas; formulários têm token CSRF e toda saída é escapada.

### Proteger uma nova página

```jsp
<%@ page contentType="text/html;charset=utf-8" pageEncoding="utf-8" %>
<%@ include file="/WEB-INF/jspf/guard.jspf" %>
<%-- a variável "usuario" já está disponível --%>
```

## Build e implantação

Pré-requisitos: JDK 17+, Maven, Tomcat 10.1, MySQL 8 e o driver `mysql-connector-j` copiado para `$CATALINA_HOME/lib` (o pool JDBC é gerenciado pelo Tomcat).

```bash
sudo mysql -u root < script.sql
mvn clean package                              # gera target/taskapp.war
sudo cp target/taskapp.war /opt/tomcat10/webapps/
sudo systemctl restart tomcat                  # o nome da unidade pode variar
```

Acesse `http://<ip-da-vm>:8080/taskapp/`. A sessão ativa pode ser conferida no Tomcat Manager (*Sessions*), e o token correspondente em `select tokenVigente, usuario from autenticacaoMais;`.

### Gerar hash de senha

```bash
java -cp target/classes br.taskapp.auth.PasswordHasher "nova-senha"
# cole o resultado na coluna senha:  UPDATE autenticacaoMais SET senha='<hash>' WHERE usuario='administrador';
# novo usuário: INSERT INTO autenticacaoMais (usuario, senha) VALUES ('fulano', '<hash>');
```

### HTTPS

Sem HTTPS, usuário e senha trafegam em claro no envio do formulário (slide 30). Em produção configure um conector TLS no Tomcat (ou proxy reverso) e habilite `<secure>true</secure>` no cookie de sessão em `web.xml`.

## ADR-001 — Stack de infraestrutura

**Status:** Aceito

### Contexto

O TaskApp precisa de uma plataforma simples para hospedar uma aplicação web Java, persistir tarefas relacionais e manter o código-fonte versionado.

### Decisão

- **Linux** será o sistema operacional do servidor por sua ampla adoção em hospedagem Java e por oferecer gerenciamento de serviços integrado.
- **MySQL** armazenará tarefas em uma tabela relacional, com suporte a transações e ampla disponibilidade de ferramentas.
- **Tomcat 10** executará a aplicação Java como contêiner servlet, mantendo a implantação focada em uma aplicação web.
- **Git**, com hospedagem no **GitHub**, controlará o histórico do código e facilitará colaboração e integração com ferramentas de desenvolvimento.
- O serviço do Tomcat será iniciado, parado e consultado com `systemctl` (por exemplo, `systemctl start tomcat`, `systemctl stop tomcat` e `systemctl status tomcat`). O nome da unidade pode variar conforme a instalação.

### Consequências

A aplicação usa um contêiner JDBC configurado no Tomcat e uma base MySQL dedicada. A configuração e a operação do servidor devem respeitar os nomes de unidades e caminhos definidos pela distribuição e pela instalação local.


## ADR-002 — Controle de sessão em login

**Status:** Aceito

### Contexto

O requisito de negócio é que o acesso ao sistema (e ao plano de assinatura) seja garantido por um token verificável no banco de dados, e não apenas por um estado em memória no navegador/servidor.

### Decisão

- O token é o ID da sessão HTTP, gravado em `autenticacaoMais` no login e conferido no banco em **toda** página protegida.
- Credenciais só trafegam por `POST`; a senha é verificada com PBKDF2 + salt (em vez do MD5 do material de aula) e nunca é guardada na sessão.
- O ID da sessão é trocado após autenticar (`changeSessionId`) para evitar *session fixation*.
- Um único token vigente por usuário; inatividade acima de 30 min invalida o token.

### Consequências

Cada requisição protegida faz uma consulta e uma atualização no MySQL (pool do Tomcat), em troca de revogação imediata e controle central de sessões. Não há bloqueio contra tentativas repetidas de senha nem cadastro de usuários pela interface — ficam como evoluções.

### Integrantes

Gabriel Costa Diares 2501810
Lucas Seganzerla Macedo 2501866
Marcos Alcantara 2403120
