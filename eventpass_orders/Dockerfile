FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /build

FROM maven:3.9-eclipse-temurin-25-alpine AS builder
WORKDIR /build

COPY pom.xml ./
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring

COPY --from=builder /build/target/*.jar app.jar
RUN chown spring:spring app.jar

USER spring:spring

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+UseContainerSupport", "-jar", "app.jar"]