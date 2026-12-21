FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21.0.8_9-jre-alpine
RUN addgroup -S eventeria && adduser -S -G eventeria eventeria \
    && mkdir -p /app/uploads && chown eventeria:eventeria /app/uploads
WORKDIR /app
COPY --from=build /build/target/eventeria-*.jar app.jar
USER eventeria
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
