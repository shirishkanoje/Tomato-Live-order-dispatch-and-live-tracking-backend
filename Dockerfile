# Stage 1: Build with Maven Wrapper & Java 25
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Pehle Maven wrapper aur pom.xml copy karo (caching ke liye fast rebuilds)
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Source code copy karke JAR build karo
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Lightweight Java 25 Runtime
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/target/live-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

# Render ke dynamic $PORT aur memory limit ke hisaab se tuned
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
