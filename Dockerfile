# Needs `sbt server/stage` first. It puts the jars in target/.
FROM eclipse-temurin:25-jre-alpine

RUN adduser -S -D -H -u 10001 vat

COPY target/out/jvm/scala-*/vat-server/universal/stage/lib/ /app/lib/

# A number, so that Kubernetes can check that it is not root
USER 10001
EXPOSE 8080

# The first two options silence Java 25 warnings about Netty and Scala.
ENTRYPOINT ["java", \
  "--enable-native-access=ALL-UNNAMED", \
  "--sun-misc-unsafe-memory-access=allow", \
  "-XX:MaxRAMPercentage=75", \
  "-cp", "/app/lib/*", \
  "io.github.birdofartemis.vat.server.Main"]
