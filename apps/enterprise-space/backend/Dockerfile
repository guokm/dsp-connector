FROM maven:3.9-eclipse-temurin-21 AS sdk-build
WORKDIR /workspace/packages/tds-business-sdk

COPY packages/tds-business-sdk/pom.xml .
COPY packages/tds-business-sdk/src src

RUN mvn -q -DskipTests install

FROM maven:3.9-eclipse-temurin-21 AS app-build
WORKDIR /workspace/apps/enterprise-space/backend

COPY --from=sdk-build /root/.m2 /root/.m2
COPY apps/enterprise-space/backend/pom.xml .
COPY apps/enterprise-space/backend/src src

RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=app-build /workspace/apps/enterprise-space/backend/target/enterprise-space-app-backend-1.0.0-SNAPSHOT.jar app.jar

EXPOSE 8096

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
