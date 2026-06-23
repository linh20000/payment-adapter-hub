# Build stage
FROM maven:3.9.9-amazoncorretto-21-debian AS build
WORKDIR /app
COPY  pom.xml ./pom.xml
COPY src ./src
RUN mvn clean package -DskipTests
RUN apt-get update && apt-get install -y tzdata
RUN cp /usr/share/zoneinfo/Asia/Ho_Chi_Minh /etc/localtime
RUN echo "Asia/Ho_Chi_Minh" > /etc/timezone
# Package stage
FROM eclipse-temurin:21-jdk-jammy
COPY --from=build /app/target/payment-0.0.1-SNAPSHOT.jar /usr/local/lib/payment.jar
EXPOSE 8840
ENTRYPOINT ["java","-jar","/usr/local/lib/payment.jar"]
