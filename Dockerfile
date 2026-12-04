# ============ Stage 1: build ============
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app

COPY . .

ARG SERVICE_NAME
RUN mvn -B clean package -DskipTests -pl ${SERVICE_NAME} -am

# ============ Stage 2: runtime ============
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

ARG SERVICE_NAME
COPY --from=builder /app/${SERVICE_NAME}/target/*.jar app.jar

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]