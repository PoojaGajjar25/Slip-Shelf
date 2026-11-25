FROM maven:3.10.0-eclipse-temurin-21-noble AS build
WORKDIR /build
COPY pom.xml ./
COPY src/ ./src/
RUN mvn -B -ntp package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
COPY --from=build /build/target/*.jar ./app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
