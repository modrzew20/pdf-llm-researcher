FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /workspace/backend
COPY backend/ .
RUN ./mvnw -B package

FROM eclipse-temurin:25-jre-alpine

WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /workspace/backend/target/pdf-llm-researcher-0.0.1-SNAPSHOT.jar app.jar
USER spring
EXPOSE 8080
ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "/app/app.jar"]