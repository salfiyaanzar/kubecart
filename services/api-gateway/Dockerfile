# syntax=docker/dockerfile:1

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination extracted

FROM eclipse-temurin:25.0.5.1_2-jre-alpine-3.24
# Apply OS security fixes published after the base image was built.
RUN apk upgrade --no-cache \
    && addgroup -S -g 10001 kubecart \
    && adduser -S -D -H -u 10001 -G kubecart kubecart
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER 10001:10001
ENV SERVER_PORT=8080 \
    MANAGEMENT_PORT=8081
EXPOSE 8080 8081
# The heap gets half the container memory; metaspace, thread stacks and native buffers need the rest.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+ExitOnOutOfMemoryError", "--enable-native-access=ALL-UNNAMED", "-jar", "app.jar"]
