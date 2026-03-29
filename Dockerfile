FROM eclipse-temurin:23-jre

WORKDIR /app

COPY target/*-jar-with-dependencies.jar app.jar

EXPOSE 12345

CMD ["java", "-cp", "app.jar", "br.upe.siga.app.App"]