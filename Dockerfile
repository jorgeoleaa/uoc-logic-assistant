# logic-api: build with the Maven Wrapper on JDK 21, run on a JRE as a non-root user.
# Tests and formatting run in CI, not here.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY logic-core/pom.xml logic-core/
COPY logic-api/pom.xml logic-api/
COPY logic-bench/pom.xml logic-bench/
RUN ./mvnw --batch-mode --no-transfer-progress -pl logic-api -am dependency:go-offline -DskipTests || true
COPY logic-core/src logic-core/src
COPY logic-api/src logic-api/src
RUN ./mvnw --batch-mode --no-transfer-progress -pl logic-api -am package \
      -DskipTests -Dspotless.check.skip=true -Djacoco.skip=true \
 && java -Djarmode=tools -jar logic-api/target/logic-api-*.jar extract --layers --launcher --destination /app

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S logic && adduser -S logic -G logic
WORKDIR /app
COPY --from=build /app/dependencies/ ./
COPY --from=build /app/spring-boot-loader/ ./
COPY --from=build /app/snapshot-dependencies/ ./
COPY --from=build /app/application/ ./
USER logic
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s \
  CMD wget -qO- http://localhost:${PORT:-8080}/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
