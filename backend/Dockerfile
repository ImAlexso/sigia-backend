# Ya compilamos en la pipeline (mvn package), en el contenedor solo necesitamos ejecutar
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Instalamos SSH
RUN apt-get update && \
    apt-get install -y --no-install-recommends openssh-server && \
    mkdir -p /var/run/sshd && \
    echo "root:Docker!" | chpasswd && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Config SSH para App Service
COPY sshd_config /etc/ssh/sshd_config

# Copiamos el jar
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

# Script de arranque: levanta sshd y luego Spring
COPY startup.sh /startup.sh
RUN chmod +x /startup.sh

# Puerto de Spring + puerto SSH que usa App Service para custom containers
EXPOSE 8080 2222

ENV JAVA_OPTS=""

ENTRYPOINT ["/startup.sh"]