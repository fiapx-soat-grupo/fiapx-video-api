# Build em duas etapas: a imagem final nao carrega Maven nem codigo-fonte.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# O pom entra primeiro para a camada de dependencias ser reaproveitada
# enquanto so o codigo muda.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
# O processamento chama o ffmpeg, como no projeto base.
RUN apk add --no-cache ffmpeg \
    && addgroup -S fiapx && adduser -S fiapx -G fiapx
WORKDIR /app
COPY --from=build /app/target/video-api-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p uploads outputs temp && chown -R fiapx:fiapx /app
# Usuario sem privilegio: o container nao roda como root.
USER fiapx
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
