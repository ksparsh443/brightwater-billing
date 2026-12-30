# syntax=docker/dockerfile:1
# Container image of billing-web. Build: docker build -t brightwater-billing .
# Base images are pinned to a tag; pin them to a digest (image@sha256:...) in your registry for reproducible builds.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY billing-data billing-data
COPY billing-services billing-services
COPY billing-web billing-web
# Tests run in the pipeline (mvn verify); the image only packages.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q package -DskipTests && cp billing-web/target/billing-web-*.jar /src/app.jar

FROM eclipse-temurin:21-jre-noble
RUN groupadd --system --gid 10001 brightwater \
    && useradd --system --uid 10001 --gid brightwater --no-create-home --shell /usr/sbin/nologin brightwater \
    && mkdir -p /opt/brightwater /var/brightwater/invoices \
    && chown brightwater:brightwater /var/brightwater/invoices
COPY --from=build --chown=root:root /src/app.jar /opt/brightwater/app.jar
USER 10001:10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "/opt/brightwater/app.jar"]
