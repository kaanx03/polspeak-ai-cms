# Builds the image of one service: docker compose build user-service
# All services share this file. The first stage builds every jar once, and Docker reuses it.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
ENV GRADLE_OPTS="-Dorg.gradle.daemon=false -Dorg.gradle.workers.max=2 -Dorg.gradle.console=plain"
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY libs libs
COPY services services
# The tests run in CI, not here.
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew -Dorg.gradle.jvmargs="-Xmx768m -XX:MaxMetaspaceSize=512m" \
      -Pkotlin.compiler.execution.strategy=in-process \
      :discovery-server:bootJar :api-gateway:bootJar :user-service:bootJar :content-service:bootJar \
      :classroom-service:bootJar :notification-service:bootJar :ai-service:bootJar

# Libraries and own code in separate layers: after a change only the small layer is new.
FROM build AS layers
ARG SERVICE
RUN cp services/$SERVICE/build/libs/$SERVICE-0.1.0.jar /app.jar && \
    java -Djarmode=tools -jar /app.jar extract --layers --launcher --destination /layers

FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S -g 10001 polspeak && adduser -S -u 10001 -G polspeak -H polspeak && \
    mkdir /data && chown polspeak:polspeak /data
WORKDIR /app
COPY --from=layers /layers/dependencies/ ./
COPY --from=layers /layers/spring-boot-loader/ ./
COPY --from=layers /layers/snapshot-dependencies/ ./
COPY --from=layers /layers/application/ ./
USER 10001
# The heap follows the memory limit of the container.
ENV JDK_JAVA_OPTIONS="-XX:MaxRAMPercentage=45 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
