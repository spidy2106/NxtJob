FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp clean package && cp target/job-*.jar /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app.jar /app/nxtjob.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=hosted
EXPOSE 8080
ENTRYPOINT ["java","-Xms48m","-Xmx240m","-XX:+UseSerialGC","-XX:ActiveProcessorCount=2","-Xss512k","-jar","/app/nxtjob.jar"]
