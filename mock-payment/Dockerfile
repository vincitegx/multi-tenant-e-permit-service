FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY MockApplication.java .
RUN javac MockApplication.java

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/MockApplication.class .
EXPOSE 8080
CMD ["java", "MockApplication"]
