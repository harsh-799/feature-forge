FROM maven:3.9.16-eclipse-temurin-21 AS build

WORKDIR /app

COPY settings.xml .
COPY pom.xml .
COPY src ./src

RUN mvn -B -s settings.xml clean package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]