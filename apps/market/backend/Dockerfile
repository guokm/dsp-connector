FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/tds-market-backend-1.0.0-SNAPSHOT.jar /app/app.jar

EXPOSE 8097
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
