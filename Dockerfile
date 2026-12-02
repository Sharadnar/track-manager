# Stage 1: build with the full JDK.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN ./gradlew --no-daemon --version
COPY src ./src
RUN ./gradlew --no-daemon installDist -x test

# Stage 2: run on the smaller JRE image as a non-root user.
FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 app
COPY --from=build /src/build/install/track-manager /opt/track-manager
USER app
ENTRYPOINT ["/opt/track-manager/bin/track-manager"]
CMD ["--seconds", "10"]
