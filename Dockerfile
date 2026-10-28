# Etapa frontend
FROM node:20-alpine AS frontend
WORKDIR /web
COPY fatifarma-frontend/package*.json ./
RUN npm ci
COPY fatifarma-frontend/ .
RUN npm run build

# Etapa backend build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY fatifarma/pom.xml .
COPY fatifarma/src ./src
COPY --from=frontend /web/dist ./src/main/resources/static
RUN mvn -q package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
RUN useradd -r -u 1001 app
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
