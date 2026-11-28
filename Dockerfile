# Imagen de producción (Railway). Etapa 1 compila con Maven; etapa 2 solo lleva el JRE y el jar.
# Se construye desde la raíz del repositorio porque el jar incluye el frontend (index.html, src/, assets/).
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml backend/pom.xml
RUN mvn -B -q -f backend/pom.xml dependency:go-offline
COPY index.html ./
COPY src ./src
COPY assets ./assets
COPY backend/src backend/src
RUN mvn -B -q -f backend/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Usuario sin privilegios: si alguien compromete la app, no es root dentro del contenedor.
RUN addgroup -S omnimelody && adduser -S omnimelody -G omnimelody && mkdir -p /app/logs && chown omnimelody /app/logs
COPY --from=build /app/backend/target/omnimelody-*.jar app.jar
USER omnimelody
ENV SPRING_PROFILES_ACTIVE=prod LOG_DIR=/app/logs JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s CMD wget -qO- http://localhost:${PORT:-8080}/actuator/health/liveness || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
