FROM eclipse-temurin:21-jdk-jammy

WORKDIR /app

# Copiamos el jar
ARG JAR_FILE=target/incidencias-backend-0.0.1-SNAPSHOT.jar
COPY ${JAR_FILE} app.jar

# Puerto estándar de Spring Boot
EXPOSE 8080

# Variables útiles para contenedor (opcional pero pro)
ENV JAVA_OPTS=""

# Arranque
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]