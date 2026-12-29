FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE_NAME
WORKDIR /workspace

COPY pom.xml .
COPY oj-judge-common/pom.xml oj-judge-common/pom.xml
COPY oj-judge-api/pom.xml oj-judge-api/pom.xml
COPY oj-judge-worker/pom.xml oj-judge-worker/pom.xml
COPY oj-judge-sandbox/pom.xml oj-judge-sandbox/pom.xml

COPY oj-judge-common oj-judge-common
COPY oj-judge-api oj-judge-api
COPY oj-judge-worker oj-judge-worker
COPY oj-judge-sandbox oj-judge-sandbox

RUN mvn -B -pl "${MODULE_NAME}" -am -DskipTests package \
    && cp "${MODULE_NAME}/target/${MODULE_NAME}-0.1.0-SNAPSHOT.jar" /workspace/app.jar

# eclipse-temurin JRE images do not reliably ship curl; install it for Compose healthchecks.
FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
