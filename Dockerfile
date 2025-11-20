FROM eclipse-temurin:17-jdk-jammy
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY . /app
RUN ./gradlew clean bootJar --no-daemon
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/build/libs/ticket-booking-spring-0.0.1-SNAPSHOT.jar"]
