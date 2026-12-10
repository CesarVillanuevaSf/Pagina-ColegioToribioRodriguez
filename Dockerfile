FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN sh ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /opt/colegio
RUN mkdir -p /var/lib/colegio/biblioteca && chown -R 10001:10001 /var/lib/colegio
COPY --from=build /app/target/demo-0.0.1-SNAPSHOT.jar /opt/colegio/colegio.jar
ENV SPRING_PROFILES_ACTIVE=prod \
    COLEGIO_BIBLIOTECA_DIR=/var/lib/colegio/biblioteca
USER 10001:10001
VOLUME ["/var/lib/colegio/biblioteca"]
EXPOSE 8080
ENTRYPOINT ["java","-jar","/opt/colegio/colegio.jar"]
