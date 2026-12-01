# Builds and runs the CodeTwin website. Hosting services (Render, Railway, Fly.io) set PORT.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY build.sh .
COPY src src
RUN sh build.sh

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/out out
COPY samples samples
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "out", "codetwin.web.WebServer"]
