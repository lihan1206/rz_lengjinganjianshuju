FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /workspace

COPY settings.xml /usr/share/maven/ref/settings.xml
COPY pom.xml .
RUN mvn -s /usr/share/maven/ref/settings.xml -q dependency:go-offline

COPY src ./src
RUN mvn -s /usr/share/maven/ref/settings.xml -q clean package -DskipTests

FROM maven:3.9-eclipse-temurin-17-alpine
WORKDIR /app
COPY --from=build /workspace/target/prismguard-backend-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
