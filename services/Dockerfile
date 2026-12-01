FROM eclipse-temurin:26-jdk-alpine AS build
ARG AF_SERVICE
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw ./
COPY services/pom.xml services/pom.xml
COPY services/${AF_SERVICE}/pom.xml services/${AF_SERVICE}/pom.xml
RUN chmod +x mvnw && ./mvnw -B -ntp -f services/${AF_SERVICE}/pom.xml -DskipTests dependency:go-offline
COPY services/security/ services/security/
COPY services/${AF_SERVICE}/src/ services/${AF_SERVICE}/src/
RUN ./mvnw -B -ntp -f services/${AF_SERVICE}/pom.xml verify && \
    cp services/${AF_SERVICE}/target/${AF_SERVICE}-1.0.0.jar /app.jar

FROM eclipse-temurin:26-jre-alpine
WORKDIR /app
COPY --from=build /app.jar ./
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
