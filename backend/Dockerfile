FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /build
# Dependencies change rarely, so they get their own cached layer.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# The pipeline runs the tests before it builds this image.
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN adduser -D -H -u 10001 echo12
USER 10001
COPY --from=build /build/target/echo12.jar /app/echo12.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/echo12.jar"]
