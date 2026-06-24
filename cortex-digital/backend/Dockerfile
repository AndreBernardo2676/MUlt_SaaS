FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd -m -u 1001 cortex && mkdir -p /app/uploads/photos /app/uploads/attachments && chown -R cortex:cortex /app
COPY --from=build /workspace/target/*.jar /app/cortex-digital-api.jar
USER cortex
EXPOSE 8080
ENV JAVA_OPTS="-Xms256m -Xmx768m"
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/cortex-digital-api.jar"]
