# Build multi-módulo una sola vez (no necesitas Java ni Maven instalados)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY common/pom.xml common/
COPY pedidos-service/pom.xml pedidos-service/
COPY reporteria-service/pom.xml reporteria-service/
COPY auditoria-service/pom.xml auditoria-service/
COPY kafka-admin-service/pom.xml kafka-admin-service/
COPY notificaciones-service/pom.xml notificaciones-service/
COPY rabbit-admin-service/pom.xml rabbit-admin-service/
RUN mvn -q -B dependency:go-offline -DskipTests || true
COPY . .
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
ARG SERVICE
COPY --from=build /src/${SERVICE}/target/${SERVICE}-1.0.0.jar app.jar
ENV JAVA_OPTS="-Xms128m -Xmx256m"
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar app.jar"]
