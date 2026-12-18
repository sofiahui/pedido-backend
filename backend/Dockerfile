# Una sola receta para los 8 microservicios. Se elige cuál con --build-arg SERVICE=ms-pedidos360-xxx
# (ver infra/apps/docker-compose.yml). La compilación es común, así que Maven corre una sola vez.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
# Las pruebas se ejecutan antes, con "mvn clean verify"; aquí solo se empaqueta.
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN useradd --system --uid 10001 app
COPY --from=build /src/${SERVICE}/target/${SERVICE}.jar /app/app.jar
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
