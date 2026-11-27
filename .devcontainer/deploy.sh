#!/usr/bin/env bash
# Compila o projeto e (re)publica o WAR no Tomcat do dev container.
# Uso (na raiz do projeto, no terminal do dev container):  bash .devcontainer/deploy.sh
set -euo pipefail
cd "$(dirname "$0")/.."

mvn -B -q clean package -DskipTests

rm -rf "$CATALINA_HOME/webapps/taskapp" "$CATALINA_HOME/webapps/taskapp.war"
cp target/taskapp.war "$CATALINA_HOME/webapps/taskapp.war"

if ! pgrep -f org.apache.catalina.startup.Bootstrap >/dev/null; then
  "$CATALINA_HOME/bin/catalina.sh" start
fi

echo
echo "Publicado. Acesse http://localhost:8080/taskapp/  (administrador / mais!)"
echo "Logs: tail -f \$CATALINA_HOME/logs/catalina.out"
