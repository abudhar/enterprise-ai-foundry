FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY foundry-core/pom.xml foundry-core/
COPY foundry-mcp/pom.xml foundry-mcp/
COPY foundry-app/pom.xml foundry-app/
COPY foundry-core/src foundry-core/src
COPY foundry-mcp/src foundry-mcp/src
COPY foundry-app/src foundry-app/src
RUN apk add --no-cache maven && mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S foundry && adduser -S foundry -G foundry
WORKDIR /app
COPY --from=build /app/foundry-app/target/foundry-app-*.jar app.jar
USER foundry
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=25s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
