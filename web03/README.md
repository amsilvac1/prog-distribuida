# Módulo `web03`

## Descripción general

`web03` es un microservicio Java 25 construido con **Helidon 4 SE** (edición funcional/imperativa, sin contenedor CDI ni anotaciones JAX-RS). Expone un endpoint REST que consulta una base de datos **PostgreSQL** mediante `DbClient` (con pool de conexiones HikariCP) y serializa los resultados a **JSON** usando JSON-B.

También está configurado con el plugin **Shadow** (`com.gradleup.shadow`) para empaquetarse como un *fat JAR* ejecutable (`Main-Class: com.progra.web03.Web03Main`). Incluye:
- `src/main/resources/application.yaml`: Configuración del servidor (`host: 0.0.0.0`, `port: 8080`) y de la conexión JDBC a `web03-db`.
- `docker-compose.yml` e `init.sql`: Levantan PostgreSQL + Adminer y crean/pueblan la tabla `books`.

---

## Estructura de clases

### 1. `Web03Main`
- **Paquete:** `com.progra.web03`
- **Archivo:** `src/main/java/com/progra/web03/Web03Main.java`

#### ¿Qué hace y cómo funciona?
Concentra el arranque del servidor, la conexión a la base de datos y el manejador de la ruta HTTP usando un enfoque programático (sin anotaciones):
- **`main()`**:
  1. Carga la configuración de `application.yaml` con `Config.create()`.
  2. Extrae las secciones `server` y `db`.
  3. Crea el cliente de base de datos `dbClient` mediante `DbClient.builder().config(configdb).build()`.
  4. Construye e inicia el servidor HTTP con `WebServer.builder()`:
     - Aplica la configuración de red (`server`).
     - Registra el soporte JSON-B (`JsonbSupport.create()`) en el `mediaContext` para serializar objetos Java a JSON.
     - Registra el enrutamiento `GET /books` apuntando al método `Web03Main::handleBooks`.
- **`handleBooks(ServerRequest req, ServerResponse res)`**:
  1. Ejecuta la consulta SQL `select * from books` con `dbClient`.
  2. Mapea cada `DbRow` a una instancia de `Book` usando `Book.builder()` (leyendo las columnas `title` e `isbn`).
  3. Envía la lista resultante con `res.send(books)`, que Helidon convierte automáticamente en un arreglo JSON gracias a `JsonbSupport`.

#### Anotaciones utilizadas
- Ninguna (Helidon SE configura rutas, JSON y base de datos mediante código Java y YAML).

---

### 2. `Book`
- **Paquete:** `com.progra.web03`
- **Archivo:** `src/main/java/com/progra/web03/Book.java`

#### ¿Qué hace y cómo funciona?
Es el modelo de datos (POJO) que representa un libro con dos atributos: `title` e `isbn`. Se utiliza para transportar las filas leídas desde PostgreSQL y serializarlas en formato JSON al cliente HTTP.

#### Anotaciones utilizadas
- **`@Builder`**: Genera automáticamente el patrón Builder (`Book.builder().title(...).isbn(...).build()`), usado en `Web03Main.handleBooks`.
- **`@Data`**: Genera getters, setters, `toString()`, `equals()`, `hashCode()` y constructor para campos requeridos. Los getters generados son esenciales para que JSON-B pueda serializar los atributos a JSON.

---

### 3. `Main`
- **Paquete:** `org.example`
- **Archivo:** `src/main/java/org/example/Main.java`

#### ¿Qué hace y cómo funciona?
Clase plantilla generada por IntelliJ IDEA con un bucle de ejemplo en `static void main()`. No se utiliza en el servicio Helidon y no contiene anotaciones.

---

## Glosario de anotaciones del módulo

| Anotación | Paquete | Nivel | ¿Qué hace? |
| :--- | :--- | :--- | :--- |
| `@Builder` | `lombok` | Clase | Genera en tiempo de compilación una clase interna `Builder` y el método estático `builder()` para instanciar objetos de forma fluida y legible. |
| `@Data` | `lombok` | Clase | Anotación compuesta de Lombok que combina `@Getter`, `@Setter`, `@ToString`, `@EqualsAndHashCode` y `@RequiredArgsConstructor` en una sola declaración. |
