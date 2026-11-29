# Stage 1: Build JAR with official Maven on Eclipse Temurin 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B || true

COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Minimal Production Runtime
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd -r sprintpilot && useradd -r -g sprintpilot sprintpilot

COPY --from=build /app/target/sprintpilot-api-*.jar /app/app.jar
RUN chown sprintpilot:sprintpilot /app/app.jar

USER sprintpilot

EXPOSE 8080

ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
