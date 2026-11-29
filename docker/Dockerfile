# Immagine runtime del backend, pubblicata su Docker Hub come vitalegi/spesucce-be (deploy/script/build-and-push-backend.ps1).
# Contesto di build: la radice del repository, dopo `mvnw package` (copia target/quarkus-app/, nessuna compilazione qui).
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S app && adduser -S app -G app

WORKDIR /deployments
COPY --chown=app:app target/quarkus-app/lib/ /deployments/lib/
COPY --chown=app:app target/quarkus-app/*.jar /deployments/
COPY --chown=app:app target/quarkus-app/app/ /deployments/app/
COPY --chown=app:app target/quarkus-app/quarkus/ /deployments/quarkus/

EXPOSE 8080
USER app
ENV JAVA_TOOL_OPTIONS="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"

HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD wget -q --spider http://localhost:8080/q/health/live || exit 1

ENTRYPOINT ["java", "-jar", "/deployments/quarkus-run.jar"]
