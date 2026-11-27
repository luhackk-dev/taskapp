# syntax=docker/dockerfile:1

# ---------- 1) Build: compila o WAR com Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# No Docker o banco não está em "localhost": usa o context.xml próprio do container
COPY docker/context.xml src/main/webapp/META-INF/context.xml
RUN --mount=type=cache,target=/root/.m2 mvn -B -q clean package -DskipTests

# ---------- 2) Runtime: Tomcat 10.1 + driver MySQL + WAR ----------
FROM tomcat:10.1-jdk17-temurin

# O pool JDBC é do Tomcat, então o driver fica em $CATALINA_HOME/lib
ARG MYSQL_CONNECTOR_VERSION=8.4.0
ADD --chmod=644 https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/${MYSQL_CONNECTOR_VERSION}/mysql-connector-j-${MYSQL_CONNECTOR_VERSION}.jar /usr/local/tomcat/lib/

# Executa como usuário sem privilégios
RUN groupadd --system tomcat \
 && useradd --system --gid tomcat --home-dir /usr/local/tomcat --shell /usr/sbin/nologin tomcat \
 && mkdir -p /usr/local/tomcat/conf/Catalina/localhost \
 && chown -R tomcat:tomcat /usr/local/tomcat/conf/Catalina /usr/local/tomcat/logs \
        /usr/local/tomcat/temp /usr/local/tomcat/work /usr/local/tomcat/webapps

COPY --from=build --chown=tomcat:tomcat /build/target/taskapp.war /usr/local/tomcat/webapps/taskapp.war

# Conexão com o banco (a senha NÃO fica na imagem: vem do docker-compose.yml / .env)
ENV CATALINA_OPTS="-Ddb.host=db -Ddb.port=3306 -Ddb.name=task_db -Ddb.user=task_user -Djava.security.egd=file:/dev/./urandom"

USER tomcat
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS -o /dev/null http://localhost:8080/taskapp/ || exit 1
