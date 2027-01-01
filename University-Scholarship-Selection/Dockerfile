FROM eclipse-temurin:17-jdk-jammy AS build

RUN apt-get update \
    && apt-get install -y --no-install-recommends ant \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

COPY build.xml ./
COPY lib ./lib
COPY src ./src
COPY test-lib ./test-lib

RUN ant clean test war

FROM tomcat:10.1-jdk17-temurin

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build /workspace/dist/scholarship-selection.war \
    /usr/local/tomcat/webapps/ROOT.war
COPY scripts/start-tomcat-container.sh /usr/local/bin/start-tomcat-container

RUN chmod 755 /usr/local/bin/start-tomcat-container

# Keep Java inside the memory limit of small free hosting plans.
ENV CATALINA_OPTS="-XX:MaxRAMPercentage=60"

EXPOSE 80

ENTRYPOINT ["/usr/local/bin/start-tomcat-container"]
