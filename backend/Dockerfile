FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /build
# Dependencies change less often than code, so they get a layer of their own.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN adduser -S app
USER app
COPY --from=build /build/target/twitter-clone-api-*.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
