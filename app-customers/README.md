# Módulo `app-customers`

## Descripción general

`app-customers` es un microservicio base desarrollado con **Spring Boot 4.2.0** (Java 25) y **Spring Cloud Consul Discovery** (`2026.0.0`).

A diferencia de `app-authors` y `app-books` (donde el registro en Consul se implementa manualmente con `AuthorsLifecycle` y `BooksLifecycle` en Quarkus), este módulo aprovecha la **autoconfiguración de Spring Boot y Spring Cloud**:
- **`spring-boot-starter-webmvc`**: Levanta el servidor web embebido y soporta controladores REST.
- **`spring-boot-starter-actuator`**: Expone automáticamente endpoints operativos como `/actuator/health`, que Consul utiliza por defecto como *health check*.
- **`spring-cloud-starter-consul-discovery`**: Registra automáticamente el microservicio en Consul al iniciar y lo desregistra al apagarse usando únicamente la configuración de `src/main/resources/application.yml` (puerto `8090`, nombre `app-customers`, Consul en `localhost:8500`).

---

## Estructura de clases

### 1. `CustomersAppMain`
- **Paquete:** `com.programacion.distribuida.customers`
- **Archivo:** `src/main/java/com/programacion/distribuida/customers/CustomersAppMain.java`

#### ¿Qué hace y cómo funciona?
Es la clase principal y punto de entrada del microservicio. Su método `main(String[] args)` invoca `SpringApplication.run(CustomersAppMain.class, args)`, lo cual:
1. Inicializa el contenedor de inversión de control (*ApplicationContext*) de Spring.
2. Lee la configuración de `application.yml`.
3. Ejecuta las autoconfiguraciones detectadas en el classpath (servidor HTTP en el puerto `8090`, endpoints de Actuator y cliente de descubrimiento/registro en Consul).
4. Escanea el paquete `com.programacion.distribuida.customers` y subpaquetes en busca de beans, controladores y servicios futuros.

#### Anotaciones utilizadas
- **`@SpringBootApplication`**: Activa la configuración principal de Spring Boot, la autoconfiguración y el escaneo de componentes.

---

## Glosario de anotaciones del módulo

| Anotación | Paquete | Nivel | ¿Qué hace? |
| :--- | :--- | :--- | :--- |
| `@SpringBootApplication` | `org.springframework.boot.autoconfigure` | Clase | Meta-anotación de conveniencia que agrupa tres anotaciones clave de Spring Boot: <br>• **`@SpringBootConfiguration`**: Marca la clase como fuente de definiciones de beans (`@Configuration`).<br>• **`@EnableAutoConfiguration`**: Configura automáticamente componentes según las dependencias presentes en Gradle (servidor web embebido, Actuator, registro automático en Consul, etc.).<br>• **`@ComponentScan`**: Escanea automáticamente el paquete actual y sus subpaquetes para detectar y registrar clases anotadas con `@Component`, `@Service`, `@Repository`, `@RestController`, etc. |
