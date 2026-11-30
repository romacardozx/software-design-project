# syntax=docker/dockerfile:1

FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Declara el JDK del contenedor para maven-toolchains-plugin
RUN mkdir -p /root/.m2 && printf '%s\n' \
    '<toolchains>' \
    '  <toolchain>' \
    '    <type>jdk</type>' \
    '    <provides><version>25</version></provides>' \
    "    <configuration><jdkHome>${JAVA_HOME}</jdkHome></configuration>" \
    '  </toolchain>' \
    '</toolchains>' > /root/.m2/toolchains.xml

COPY mvnw pom.xml lombok.config ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B \
    && find target -maxdepth 1 -name '*.jar' ! -name '*.original' -exec cp {} target/app.jar \;

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/target/app.jar app.jar
RUN chown app:app app.jar

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70.0", "-jar", "app.jar"]
