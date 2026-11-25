# Immagine runtime del backend.
# Il contesto di build e' la cartella che contiene `quarkus-app/` (output di `mvnw package`),
# copiata sul Raspberry insieme a questo Dockerfile: nessuna compilazione avviene qui.
# Per aggiornare solo l'immagine padre: `docker compose build --pull && docker compose up -d`.
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S app && adduser -S app -G app

WORKDIR /deployments
COPY --chown=app:app quarkus-app/lib/ /deployments/lib/
COPY --chown=app:app quarkus-app/*.jar /deployments/
COPY --chown=app:app quarkus-app/app/ /deployments/app/
COPY --chown=app:app quarkus-app/quarkus/ /deployments/quarkus/

EXPOSE 8080
USER app
ENV JAVA_TOOL_OPTIONS="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"

HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD wget -q --spider http://localhost:8080/q/health/live || exit 1

ENTRYPOINT ["java", "-jar", "/deployments/quarkus-run.jar"]
