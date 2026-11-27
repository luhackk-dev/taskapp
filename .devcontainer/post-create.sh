#!/usr/bin/env bash
set -euo pipefail
echo "Aquecendo o cache do Maven..."
mvn -B -q -DskipTests compile || echo "(aviso) não foi possível baixar dependências agora; o deploy.sh tentará de novo."
cat <<'MSG'

Ambiente pronto.
  Publicar/atualizar a aplicação:  bash .devcontainer/deploy.sh
  Abrir no navegador:              http://localhost:8080/taskapp/
  Acessar o banco:                 mysql -h 127.0.0.1 -u task_user -padmin123 task_db
MSG
