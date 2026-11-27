# TaskApp com Docker e Dev Container

## Onde colocar os arquivos

Descompacte o zip **na raiz do projeto** (a mesma pasta do `pom.xml` e do `script.sql`). O resultado deve ficar assim:

```
saasproject-main/
├── .devcontainer/
│   ├── Dockerfile            ← imagem de desenvolvimento (JDK 17 + Maven + Tomcat 10.1)
│   ├── devcontainer.json     ← configuração do VS Code
│   ├── docker-compose.yml    ← dev container + MySQL
│   ├── deploy.sh             ← compila e publica o WAR no Tomcat do dev container
│   └── post-create.sh
├── docker/
│   └── context.xml           ← context.xml usado só dentro do Docker (banco = host "db")
├── src/ ...                  (já existe)
├── .dockerignore
├── .env.example              ← copie para .env e troque as senhas
├── .gitattributes            ← mantém os .sh com quebra de linha LF
├── Dockerfile                ← imagem final: Tomcat 10.1 + driver MySQL + taskapp.war
├── docker-compose.yml        ← app + MySQL
├── pom.xml                   (já existe)
└── script.sql                (já existe — usado também para criar o banco no container)
```

Nenhum arquivo existente é alterado. O `src/main/webapp/META-INF/context.xml` continua apontando para `localhost` (VM); o Dockerfile troca por `docker/context.xml` só durante o build da imagem.

## A) Rodar a aplicação com Docker (sem instalar nada além do Docker)

```bash
cp .env.example .env        # edite as senhas
docker compose up --build
```

Acesse `http://localhost:8080/taskapp/` com **administrador / mais!**.

| Comando | O que faz |
|---|---|
| `docker compose up --build -d` | sobe em segundo plano, recompilando |
| `docker compose logs -f app` | logs do Tomcat |
| `docker compose exec db mysql -uroot -p task_db` | entra no MySQL |
| `docker compose down` | para (mantém os dados) |
| `docker compose down -v` | para e **apaga o banco** (o `script.sql` roda de novo na próxima subida) |

O `script.sql` só é executado quando o volume do banco é criado. Se alterá-lo, use `docker compose down -v` para recriar.

## B) Dev Container (VS Code)

1. Instale o Docker e a extensão **Dev Containers** no VS Code.
2. Abra a pasta do projeto e use **F1 → Dev Containers: Reopen in Container**.
3. No terminal do container: `bash .devcontainer/deploy.sh`
4. Acesse `http://localhost:8080/taskapp/`.

A cada mudança no código, rode o `deploy.sh` de novo. No dev container o MySQL é acessível como `localhost:3306`, por isso o `context.xml` original funciona sem alterações.

## Observações

- As senhas padrão (`root123`, `admin123`) são só para estudo. Troque no `.env` antes de expor fora do seu computador.
- Se o nome do repositório/pasta mudar, o dev container continua funcionando: o caminho `/workspaces/taskapp` é fixo no `devcontainer.json` e no `docker-compose.yml`.
- Sem HTTPS, a senha de login trafega em claro. Para uso real, coloque um proxy reverso com TLS na frente do Tomcat.
