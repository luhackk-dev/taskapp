# Ambiente de desenvolvimento: JDK 17 + Maven + o MESMO Tomcat 10.1 da imagem final
FROM tomcat:10.1-jdk17-temurin

RUN apt-get update \
 && apt-get install -y --no-install-recommends git maven mysql-client sudo \
 && rm -rf /var/lib/apt/lists/*

# Driver MySQL no Tomcat (o pool JDBC é gerenciado por ele)
ARG MYSQL_CONNECTOR_VERSION=8.4.0
ADD --chmod=644 https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/${MYSQL_CONNECTOR_VERSION}/mysql-connector-j-${MYSQL_CONNECTOR_VERSION}.jar /usr/local/tomcat/lib/

# Usuário de trabalho do VS Code (dono do Tomcat para poder iniciá-lo e publicar o WAR)
ARG USERNAME=vscode
RUN useradd --create-home --shell /bin/bash ${USERNAME} \
 && echo "${USERNAME} ALL=(ALL) NOPASSWD:ALL" > /etc/sudoers.d/${USERNAME} \
 && chmod 0440 /etc/sudoers.d/${USERNAME} \
 && chown -R ${USERNAME}:${USERNAME} /usr/local/tomcat
