FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/main ./src/main
RUN mvn -B -Dmaven.test.skip=true clean package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/store.jar
USER 10001
ENV JAVA_TOOL_OPTIONS="-Xmx260m -XX:+UseSerialGC -Xss512k"
EXPOSE 10000
ENTRYPOINT ["java","-jar","/app/store.jar"]
