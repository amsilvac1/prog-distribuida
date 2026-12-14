plugins {
    id("java")
    id("io.quarkus") version "4.0.2"
    id("io.freefair.lombok") version "9.8.3"
}

group = "com.programacion.distribuida"
version = "1.0.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val quarkusVersion = "4.0.2"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

dependencies {
    implementation(enforcedPlatform("io.quarkus.platform:quarkus-bom:${quarkusVersion}"))

    // CDI
    implementation("io.quarkus:quarkus-arc")

    // REST + JSON-B
    implementation("io.quarkus:quarkus-rest")
    implementation("io.quarkus:quarkus-rest-jsonb")

    // JPA + Panache + PostgreSQL
    implementation("io.quarkus:quarkus-hibernate-orm")
    implementation("io.quarkus:quarkus-hibernate-orm-panache")
    implementation("io.quarkus:quarkus-jdbc-postgresql")

    // Flyway para migraciones de esquema
    implementation("io.quarkus:quarkus-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")

    // MicroProfile REST Client
    implementation("io.quarkus:quarkus-rest-client")
    implementation("io.quarkus:quarkus-rest-client-jsonb")

    // Service Discovery (Consul) + Load Balancing (SmallRye Stork)
    implementation("io.smallrye.reactive:smallrye-mutiny-vertx-consul-client")
    implementation("io.quarkus:quarkus-smallrye-stork")
    implementation("io.smallrye.stork:stork-service-discovery-consul")
    implementation("io.smallrye.stork:stork-service-discovery-static-list")
    implementation("io.quarkus:quarkus-jackson")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}
