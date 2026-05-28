# Build: docker build -t url-shortener .
# Run with same env as local (point at compose network hosts or host.docker.internal).
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/distributed-url-shortener-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
