# Build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
# Os testes rodam no CI (GitHub Actions); aqui so empacota
RUN mvn -q -B package -DskipTests
# Jar "extraido" (classes fora do fat jar): requisito do cache de classes (CDS) abaixo
RUN java -Djarmode=tools -jar target/study-tracker-api-*.jar extract --destination /app/extracted

# Runtime
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/extracted/ ./
# O cache CDS guarda o caminho do jar: o nome precisa ser o mesmo no treino e na execucao
RUN mv study-tracker-api-*.jar app.jar

# Inicio mais rapido (o plano gratuito do Render tem pouca CPU e a API levava ~3,5 min para subir):
# - Cache de classes (CDS): uma "execucao de treino" sobe o contexto do Spring sem banco
#   (spring.context.exit=onRefresh) e grava as classes carregadas em app.jsa. Se o treino falhar, o
#   build continua e a JVM so ignora o cache (-Xshare:auto).
# - JIT so de nivel 1 e GC serial: menos trabalho de CPU na subida; para esta API o desempenho basta.
RUN java -XX:ArchiveClassesAtExit=app.jsa -XX:TieredStopAtLevel=1 -XX:+UseSerialGC \
        -Dspring.context.exit=onRefresh \
        -jar app.jar \
        --spring.flyway.enabled=false \
        --spring.jpa.hibernate.ddl-auto=none \
        --spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
        --spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
        > /tmp/cds-training.log 2>&1 \
    ; ls -lh app.jsa 2>/dev/null || (echo "Aviso: cache CDS nao gerado"; tail -20 /tmp/cds-training.log)

USER app
EXPOSE 8080
# JAVA_TOOL_OPTIONS (memoria) pode ser trocado no Render; as opcoes de inicio ficam no ENTRYPOINT.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-Xshare:auto", "-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-jar", "app.jar"]
