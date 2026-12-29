FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw
RUN ./mvnw -B dependency:go-offline
COPY src src
RUN ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home mnp
COPY --from=build /workspace/target/*.jar app.jar
USER mnp
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
