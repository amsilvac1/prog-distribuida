# Módulo `app-books`

## Descripción general

`app-books` es un microservicio desarrollado con **Quarkus 3.40** (Java 25) encargado de gestionar el catálogo de **libros** y su **inventario** en PostgreSQL (`books-db`), enriqueciendo cada libro con la lista de sus **autores** obtenida de forma remota desde el microservicio `app-authors`.

Sus principales características arquitectónicas son:
- **API REST en JSON** con Quarkus REST + JSON-B (puerto por defecto `8080`).
- **Persistencia ORM** con Hibernate ORM + Panache (`Book` e `Inventory` en relación 1:1).
- **Comunicación entre microservicios** mediante **MicroProfile REST Client** (`AuthorRestClient`).
- **Descubrimiento dinámico de servicios y balanceo de carga del lado del cliente** mediante **SmallRye Stork** conectado a **Consul** con estrategia `round-robin` (`application.properties`).
- **Autoregistro en Consul** al iniciar y desregistro al apagar mediante `Vert.x Consul Client` (`BooksLifecycle`).

---

## Estructura de clases

### 1. Ciclo de vida y Service Discovery

#### `BooksLifecycle`
- **Paquete:** `com.programacion.distribuida.books`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/BooksLifecycle.java`

##### ¿Qué hace y cómo funciona?
Registra y elimina la instancia de `app-books` en **Consul**:
1. Inyecta `consul.host`, `consul.port`, `quarkus.http.port` y `app.name`.
2. **`construct()`** (`@PostConstruct`): Construye el identificador único `serviceId` con formato `<appName>-<ipAddress>:<appPort>`.
3. **`consulClient(Vertx)`**: Método auxiliar que instancia un `ConsulClient` apuntando al host y puerto configurados.
4. **`init(StartupEvent, Vertx)`**: Al arrancar la aplicación, obtiene el hostname local, configura un *health check* HTTP hacia `/ping` cada `10s` (con desregistro automático tras `10s` de fallo) y registra el servicio en Consul.
5. **`destroy(ShutdownEvent, Vertx)`**: Al detenerse Quarkus, desregistra el `serviceId` en Consul.

##### Anotaciones utilizadas
- **`@ApplicationScoped`**, **`@Inject`**, **`@ConfigProperty`**, **`@PostConstruct`**, **`@Observes`**.

---

### 2. Capa de persistencia (Entidades JPA)

#### `Book`
- **Paquete:** `com.programacion.distribuida.books.db`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/db/Book.java`

##### ¿Qué hace y cómo funciona?
Entidad JPA mapeada a la tabla `books`. Su clave primaria es `isbn` (`String`) y posee `title`, `price` (`BigDecimal`) y una referencia bidireccional 1:1 hacia `Inventory` (donde `Inventory` es el dueño de la relación mediante `mappedBy = "book"`).

##### Anotaciones utilizadas
- **`@Entity`**: Marca la clase como entidad JPA.
- **`@Table(name = "books")`**: Define la tabla destino `books`.
- **`@Getter` / `@Setter` / `@ToString`** (Lombok): Generan getters, setters y `toString()`.
- **`@Id`**: Marca `isbn` como clave primaria.
- **`@OneToOne(mappedBy = "book")`**: Declara el lado inverso de una relación uno-a-uno con `Inventory`, indicando que la clave foránea se mapea en el atributo `book` de `Inventory`.

---

#### `Inventory`
- **Paquete:** `com.programacion.distribuida.books.db`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/db/Inventory.java`

##### ¿Qué hace y cómo funciona?
Entidad JPA mapeada a la tabla `inventory`. Almacena `sold` (vendidos) y `supplied` (abastecidos) para un libro. Comparte la clave primaria con `Book` usando la columna `book_isbn` como clave primaria y clave foránea a la vez.

Incluye protecciones explícitas en el campo `book` (`@JsonbTransient` y `@ToString.Exclude`) para **evitar ciclos infinitos** (`StackOverflowError`) cuando se serializa un `Book` a JSON o se llama a `toString()`, ya que `Book` apunta a `Inventory` e `Inventory` apunta de vuelta a `Book`.

##### Anotaciones utilizadas
- **`@Entity`**, **`@Table(name = "inventory")`**, **`@Getter`**, **`@Setter`**, **`@ToString`**.
- **`@Id`**: Declara que la relación `book` actúa como clave primaria de `inventory`.
- **`@OneToOne`**: Lado propietario de la relación uno-a-uno con `Book`.
- **`@JoinColumn(name = "book_isbn")`**: Especifica la columna de clave foránea que enlaza con `books.isbn`.
- **`@JsonbTransient`**: Indica a JSON-B que ignore el campo `book` durante la serialización/deserialización JSON, rompiendo referencias circulares.
- **`@ToString.Exclude`**: Indica a Lombok que excluya el campo `book` del método `toString()` generado, evitando recursión infinita.

---

### 3. Capa de DTOs (Data Transfer Objects)

#### `AuthorDto`
- **Paquete:** `com.programacion.distribuida.books.dtos`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/dtos/AuthorDto.java`

##### ¿Qué hace y cómo funciona?
Objeto de transferencia de datos que representa la estructura JSON devuelta por el microservicio `app-authors` (`id` y `name`). Se utiliza para deserializar las respuestas de `AuthorRestClient` e incrustarlas dentro de `BookDto`.

##### Anotaciones utilizadas
- **`@Getter` / `@Setter` / `@ToString` / `@Builder`** (Lombok).
- **`@NoArgsConstructor`**: Genera un constructor sin argumentos (requerido por JSON-B para instanciar el objeto al deserializar JSON).
- **`@AllArgsConstructor`**: Genera un constructor con todos los campos (utilizado también por `@Builder`).

---

#### `BookDto`
- **Paquete:** `com.programacion.distribuida.books.dtos`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/dtos/BookDto.java`

##### ¿Qué hace y cómo funciona?
DTO que representa la respuesta consolidada del microservicio `app-books`. Aplana los campos de `Book` (`isbn`, `title`, `price`), los datos de `Inventory` (`inventorySold`, `inventorySupplied`) y agrega la lista remota `List<AuthorDto> authors`.

##### Anotaciones utilizadas
- **`@Getter` / `@Setter` / `@ToString` / `@Builder`** (Lombok): Permiten construir el DTO de forma fluida en `BookServiceImpl.toDto(...)` y serializarlo a JSON.

---

### 4. Cliente REST y configuración

#### `AuthorRestClient`
- **Paquete:** `com.programacion.distribuida.books.clients`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/clients/AuthorRestClient.java`

##### ¿Qué hace y cómo funciona?
Interfaz declarativa de **MicroProfile REST Client** que actúa como proxy HTTP hacia el microservicio `app-authors`.
- Define `baseUri = "stork://authors-api"`, lo que indica a Quarkus que resuelva la dirección real a través de **SmallRye Stork**. En `application.properties`, `authors-api` está configurado para descubrir instancias de `app-authors` en **Consul** (refrescando cada `5s`) y repartir las peticiones con balanceo **`round-robin`**.
- **`findByBook(String isbn)`**: Realiza una llamada HTTP `GET` a `stork://authors-api/authors/find/{isbn}` y deserializa automáticamente el arreglo JSON en `List<AuthorDto>`.

##### Anotaciones utilizadas
- **`@Path("/authors")`**: Prefijo de ruta del servicio remoto.
- **`@Produces(MediaType.APPLICATION_JSON)`** y **`@Consumes(MediaType.APPLICATION_JSON)`**: Configuran los encabezados `Accept` / `Content-Type` en formato JSON.
- **`@RegisterRestClient(baseUri = "stork://authors-api")`**: Registra la interfaz como un cliente REST gestionado por CDI y establece su URI base usando el esquema `stork://`.
- **`@GET`**, **`@Path("/find/{isbn}")`**, **`@PathParam("isbn")`**: Mapean el método Java a la petición HTTP remota correspondiente.

---

#### `RestClientConfig`
- **Paquete:** `com.programacion.distribuida.books.config`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/config/RestClientConfig.java`

##### ¿Qué hace y cómo funciona?
Clase de configuración CDI que demuestra cómo construir **programáticamente** una instancia de `AuthorRestClient` mediante `RestClientBuilder.newBuilder().baseUri(...).build(AuthorRestClient.class)` leyendo la propiedad `app.authors.url`.

> **Nota importante:** En el código actual, `BookServiceImpl` inyecta `AuthorRestClient` con el calificador `@RestClient`, por lo que utiliza el proxy declarativo registrado por `@RegisterRestClient(baseUri = "stork://authors-api")` (y no este método productor sin calificador; además, `app.authors.url` está comentado en `microprofile-config.properties`). Esta clase queda como ejemplo del patrón **CDI Producer** para clientes REST.

##### Anotaciones utilizadas
- **`@ApplicationScoped`** (clase y método): Define el alcance singleton del configurador y del bean producido.
- **`@Inject`** y **`@ConfigProperty(name = "app.authors.url")`**: Inyectan la URL base desde MicroProfile Config.
- **`@Produces`** (`jakarta.enterprise.inject.Produces`): ¡Cuidado! A diferencia del `@Produces` de JAX-RS, este pertenece a **CDI** y declara un **método productor** que fabrica un bean para ser inyectado en otras clases.

---

### 5. Capa de repositorio

#### `BookRepository`
- **Paquete:** `com.programacion.distribuida.books.repo`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/repo/BookRepository.java`
- **Implementa:** `PanacheRepositoryBase<Book, String>`

##### ¿Qué hace y cómo funciona?
Repositorio Panache para la entidad `Book` cuya clave primaria es `String` (`isbn`). Sin necesidad de escribir código adicional, provee métodos como `streamAll()`, `listAll()`, `findByIdOptional(isbn)`, `persist(...)`, etc.

##### Anotaciones utilizadas
- **`@ApplicationScoped`**: Bean CDI único en la aplicación.
- **`@Transactional`**: Ejecuta las operaciones del repositorio dentro de una transacción de base de datos.

---

### 6. Capa de servicios (Lógica de negocio)

#### `BookService`
- **Paquete:** `com.programacion.distribuida.books.services.interfaces`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/services/interfaces/BookService.java`

##### ¿Qué hace y cómo funciona?
Interfaz que define el contrato de negocio para consultar libros (`findAll()` y `findByIdOptional(String isbn)`), desacoplando la capa REST de la implementación concreta. No tiene anotaciones.

---

#### `BookServiceImpl`
- **Paquete:** `com.programacion.distribuida.books.services.impl`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/services/impl/BookServiceImpl.java`
- **Implementa:** `BookService`

##### ¿Qué hace y cómo funciona?
Orquesta los datos locales (BD de libros/inventario) con los datos remotos (microservicio `app-authors`):
- Recibe `BookRepository` y `@RestClient AuthorRestClient` mediante inyección por constructor.
- **`toDto(Book book)`**: Transforma una entidad `Book` y su `Inventory` (validando si es `null`) en un `BookDto`.
- **`findAll()`**: Recorre todos los libros con `bookRepositoryImpl.streamAll()`, los convierte a `BookDto` y, para cada libro, invoca `authorRestClient.findByBook(isbn)` para adjuntar sus autores.
- **`findByIdOptional(String isbn)`**: Consulta los autores por ISBN, busca el libro en BD y, si existe, lo transforma a `BookDto` asignándole la lista de autores.

##### Anotaciones utilizadas
- **`@ApplicationScoped`**: Bean CDI singleton que implementa `BookService`.
- **`@Transactional`**: Mantiene abierta la transacción y la sesión de Hibernate durante el procesamiento (necesario, por ejemplo, para `streamAll()` y la carga de relaciones).
- **`@Inject`**: Indica el constructor que CDI debe usar para inyectar dependencias.
- **`@RestClient`**: Calificador de MicroProfile REST Client que indica a CDI que inyecte el proxy HTTP generado para `AuthorRestClient` (resuelto mediante `@RegisterRestClient`).

---

### 7. Capa REST (Endpoints)

#### `BookRest`
- **Paquete:** `com.programacion.distribuida.books.rest`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/rest/BookRest.java`

##### ¿Qué hace y cómo funciona?
Expone la API REST de libros bajo `/books` en formato JSON e inyecta `BookService` por constructor:
- **`GET /books` (`findAll()`)**: Devuelve la lista completa de `BookDto` (libro + inventario + autores).
- **`GET /books/{isbn}` (`getById(String isbn)`)**: Busca un libro por ISBN y devuelve `200 OK` con el `BookDto` o `404 Not Found` si no existe.
- **`GET /books/test` (`test()`)**: Endpoint de diagnóstico para inspeccionar **SmallRye Stork** en tiempo de ejecución: lista los servicios registrados en `Stork.getInstance()`, imprime las instancias activas (`host:port`), consulta el servicio `authors-api` y ejecuta su `LoadBalancer` para imprimir la instancia seleccionada.

##### Anotaciones utilizadas
- **`@Path("/books")`**: Ruta base del controlador REST.
- **`@Produces(MediaType.APPLICATION_JSON)`** y **`@Consumes(MediaType.APPLICATION_JSON)`** (JAX-RS).
- **`@Inject`**: Inyección por constructor de `BookService`.
- **`@GET`**, **`@Path("/{isbn}")`**, **`@Path("test")`**, **`@PathParam("isbn")`**.

---

#### `PingRest`
- **Paquete:** `com.programacion.distribuida.books.rest`
- **Archivo:** `src/main/java/com/programacion/distribuida/books/rest/PingRest.java`

##### ¿Qué hace y cómo funciona?
Expone `GET /ping` devolviendo `"pong"`, usado por Consul para validar periódicamente el estado de salud del microservicio `app-books`.

##### Anotaciones utilizadas
- **`@Path("/ping")`**, **`@GET`**.

---

## Glosario completo de anotaciones del módulo

### CDI, MicroProfile Config y REST Client
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@ApplicationScoped` | `jakarta.enterprise.context` | Mantiene una única instancia del bean durante toda la vida de la aplicación. |
| `@Inject` | `jakarta.inject` | Solicita a CDI la inyección de una dependencia en un campo o constructor. |
| `@Produces` *(CDI)* | `jakarta.enterprise.inject` | Marca un método como **productor CDI**, encargado de fabricar y exponer un bean inyectable (no confundir con `jakarta.ws.rs.Produces`). |
| `@ConfigProperty` | `org.eclipse.microprofile.config.inject` | Inyecta valores desde archivos de configuración, variables de entorno o propiedades del sistema. |
| `@PostConstruct` | `jakarta.annotation` | Ejecuta el método automáticamente después de construir el bean e inyectar sus dependencias. |
| `@Observes` | `jakarta.enterprise.event` | Suscribe un método a eventos CDI/Quarkus (`StartupEvent`, `ShutdownEvent`). |
| `@Transactional` | `jakarta.transaction` | Abre y gestiona automáticamente una transacción JTA alrededor de los métodos anotados. |
| `@RegisterRestClient` | `org.eclipse.microprofile.rest.client.inject` | Registra una interfaz Java como cliente HTTP declarativo de MicroProfile REST Client, con soporte para `baseUri` (incluyendo `stork://`). |
| `@RestClient` | `org.eclipse.microprofile.rest.client.inject` | Calificador CDI utilizado en el punto de inyección para solicitar la instancia proxy de un cliente registrado con `@RegisterRestClient`. |

### JAX-RS / Quarkus REST y JSON-B
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Path` | `jakarta.ws.rs` | Define la ruta URI de una clase o método (tanto en servidores REST como en interfaces de cliente REST). |
| `@GET` | `jakarta.ws.rs` | Asocia un método al verbo HTTP `GET`. |
| `@Produces` *(JAX-RS)* | `jakarta.ws.rs` | Indica el tipo MIME que genera el recurso (o espera recibir el cliente REST), p. ej. `application/json`. |
| `@Consumes` | `jakarta.ws.rs` | Indica el tipo MIME que consume un recurso (o envía un cliente REST). |
| `@PathParam` | `jakarta.ws.rs` | Vincula un parámetro de la ruta URL `{...}` con un argumento del método Java. |
| `@JsonbTransient` | `jakarta.json.bind.annotation` | Excluye un campo de la serialización y deserialización JSON con JSON-B (evita recursión infinita en relaciones bidireccionales). |

### JPA / Hibernate ORM
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Entity` | `jakarta.persistence` | Marca una clase como entidad persistente de JPA. |
| `@Table` | `jakarta.persistence` | Especifica el nombre de la tabla en la base de datos. |
| `@Id` | `jakarta.persistence` | Define la clave primaria de la entidad. |
| `@OneToOne` | `jakarta.persistence` | Define una relación uno-a-uno entre dos entidades (`mappedBy` indica el lado inverso). |
| `@JoinColumn` | `jakarta.persistence` | Especifica la columna de clave foránea que materializa la relación en la tabla. |

### Lombok
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Getter` | `lombok` | Genera métodos `get` para todos los atributos. |
| `@Setter` | `lombok` | Genera métodos `set` para todos los atributos no `final`. |
| `@ToString` | `lombok` | Genera el método `toString()` con los campos de la clase. |
| `@ToString.Exclude` | `lombok` | Excluye un campo concreto del `toString()` generado (evita `StackOverflowError` en relaciones bidireccionales). |
| `@Builder` | `lombok` | Genera el patrón Builder para construir instancias de forma fluida. |
| `@NoArgsConstructor` | `lombok` | Genera un constructor público sin parámetros (necesario para librerías de serialización como JSON-B). |
| `@AllArgsConstructor` | `lombok` | Genera un constructor que recibe todos los campos de la clase como parámetros. |
