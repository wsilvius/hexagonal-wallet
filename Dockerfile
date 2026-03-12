# ============================================================
# Stage 1 – Build
# ============================================================
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /workspace

# Copiar Gradle wrapper y archivos de configuración primero (mejor caché de capas)
COPY gradlew gradlew.bat settings.gradle build.gradle ./
COPY gradle ./gradle

# Copiar build scripts de cada módulo
COPY domain/build.gradle      ./domain/
COPY application/build.gradle ./application/
COPY infrastructure/build.gradle ./infrastructure/

# Descargar dependencias de forma aislada (capa cacheable)
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon --quiet || true

# Copiar fuentes
COPY domain/src      ./domain/src
COPY application/src ./application/src
COPY infrastructure/src ./infrastructure/src

# Compilar y generar el fat JAR (sin tests)
RUN ./gradlew :infrastructure:bootJar --no-daemon -x test

# ============================================================
# Stage 2 – Runtime
# ============================================================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Usuario no-root por seguridad (buena práctica OWASP)
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /workspace/infrastructure/build/libs/*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
