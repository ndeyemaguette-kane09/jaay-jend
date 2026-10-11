FROM maven:3.9-eclipse-temurin-17 AS construction
ARG MODULE=app
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests -pl ${MODULE} -am package \
 && cp ${MODULE}/target/${MODULE}-*.jar /src/application.jar

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 --home /app jaayjend \
 && mkdir -p /app/donnees \
 && chown -R jaayjend /app
WORKDIR /app
COPY --from=construction /src/application.jar /app/application.jar
USER jaayjend
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
