FROM eclipse-temurin:23-jre

WORKDIR /app

RUN apt-get update && \
    apt-get install -y docker.io && \
    rm -rf /var/lib/apt/lists/*

COPY target/*-jar-with-dependencies.jar dispatcher.jar

EXPOSE 12345

CMD ["java", "-cp", "dispatcher.jar", "br.upe.siga.dispatcher.DispatcherApp"]