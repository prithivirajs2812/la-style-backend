ARG JAVA_VER=26

# ---- build stage ----
FROM eclipse-temurin:${JAVA_VER}-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && cp target/*.jar app.jar

# ---- runtime stage ----
FROM eclipse-temurin:${JAVA_VER}-jre
WORKDIR /app
RUN useradd --system --uid 1001 appuser
COPY --from=build /app/app.jar app.jar
USER appuser
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
