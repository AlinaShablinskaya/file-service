FROM eclipse-temurin:24-jre-noble

WORKDIR /app

COPY build/libs/*.jar app.jar

EXPOSE 8101

ENTRYPOINT ["java", "-jar", "app.jar"]
