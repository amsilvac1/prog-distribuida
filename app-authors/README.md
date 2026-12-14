# Módulo `app-authors`

## Descripción general

`app-authors` es un microservicio desarrollado con **Quarkus 3.40** (Java 25) encargado de gestionar y consultar los **autores** y su relación con los libros en una base de datos **PostgreSQL** (`books-db`).

Sus principales capacidades son:
- **API REST en JSON** con Quarkus REST + JSON-B (puerto por defecto `8070`).
- **Persistencia ORM** con Hibernate ORM + Panache (`PanacheRepositoryBase`).
- **Control de versiones de esquema de BD** con **Flyway** (`src/main/resources/db/migration/V1.0.1__crear-tablas-autores.sql` y `V1.0.2__crear-tabla-libro.sql`).
- **Registro y descubrimiento de servicios (Service Discovery)** con **Consul** a través de `Vert.x Consul Client`, incluyendo *health checks* HTTP periódicos hacia `/ping`.
- **Configuración externalizada** mediante **MicroProfile Config** (`application.properties` y `META-INF/microprofile-config.properties`).

---

## Estructura de clases

### 1. Ciclo de vida y Service Discovery

#### `AuthorsLifecycle`
- **Paquete:** `com.programacion.distribuida.authors`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/AuthorsLifecycle.java`

##### ¿Qué hace y cómo funciona?
Escucha los eventos de arranque y apagado de Quarkus para registrar y eliminar automáticamente esta instancia del microservicio en **Consul**:
1. Inyecta la configuración de Consul (`consul.host`, `consul.port`), el puerto HTTP de la app (`quarkus.http.port`) y el nombre del servicio (`app.name`).
2. **`construct()`**: Se ejecuta justo después de la inyección de dependencias (`@PostConstruct`) y genera un identificador único `serviceId` con el formato `<appName>-<hostname>:<appPort>`.
3. **`init(StartupEvent, Vertx)`**: Se dispara al iniciar Quarkus (`@Observes StartupEvent`). Crea un `ConsulClient`, define un *health check* HTTP hacia `http://<hostname>:<appPort>/ping` cada `10s` (desregistrando el servicio tras `10s` si falla) y registra la instancia bajo el nombre `app-authors`.
4. **`destroy(ShutdownEvent, Vertx)`**: Se dispara al detener la aplicación (`@Observes ShutdownEvent`) y llama a `deregisterService(serviceId)` para dar de baja la instancia en Consul.

##### Anotaciones utilizadas
- **`@ApplicationScoped`**: Crea una única instancia (singleton gestionado por CDI) para toda la vida de la aplicación.
- **`@Inject`**: Solicita al contenedor CDI que inyecte una dependencia o propiedad.
- **`@ConfigProperty(name = ..., defaultValue = ...)`**: Inyecta el valor de una propiedad desde MicroProfile Config (y usa `defaultValue` si no está definida).
- **`@PostConstruct`**: Marca un método para ejecutarse automáticamente una sola vez inmediatamente después de crear el bean e inyectar sus campos.
- **`@Observes`**: Convierte el método en un observador de eventos CDI (en este caso, `StartupEvent` y `ShutdownEvent` de Quarkus).

---

### 2. Capa de persistencia (Entidades JPA)

#### `Author`
- **Paquete:** `com.programacion.distribuida.authors.db`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/db/Author.java`

##### ¿Qué hace y cómo funciona?
Entidad JPA que representa un autor en la tabla `authors`. Contiene un `id` entero autogenerado por la base de datos y el campo `name`.

##### Anotaciones utilizadas
- **`@Entity`**: Declara que la clase es una entidad persistente de JPA mapeada a una tabla relacional.
- **`@Table(name = "authors")`**: Especifica el nombre exacto de la tabla en la base de datos.
- **`@Getter` / `@Setter` / `@ToString`** (Lombok): Generan getters, setters y `toString()` en tiempo de compilación.
- **`@Id`**: Marca el atributo `id` como la clave primaria de la tabla.
- **`@GeneratedValue(strategy = GenerationType.IDENTITY)`**: Delega la generación del valor de la clave primaria a una columna autoincremental/identity de PostgreSQL.

---

#### `BookAuthorId`
- **Paquete:** `com.programacion.distribuida.authors.db`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/db/BookAuthorId.java`

##### ¿Qué hace y cómo funciona?
Representa la **clave primaria compuesta** de la tabla intermedia `books_authors`, formada por `authorsId` (columna `authors_id`) y `booksIsbn` (columna `books_isbn`). Implementa `equals` y `hashCode` (mediante Lombok), requisito obligatorio de JPA para claves compuestas.

##### Anotaciones utilizadas
- **`@Embeddable`**: Indica que esta clase no es una entidad independiente, sino un tipo de valor que puede incrustarse dentro de una entidad (en este caso, como clave compuesta en `BookAuthor`).
- **`@Table(name = "books_authors")`**: Presente en el código, aunque en JPA el nombre de tabla lo determina la entidad contenedora (`BookAuthor`) y no la clase `@Embeddable`.
- **`@Getter` / `@Setter` / `@EqualsAndHashCode`** (Lombok): Generan getters, setters, `equals()` y `hashCode()`.
- **`@Column(name = ...)`**: Mapea cada atributo Java a su columna exacta en SQL (`authors_id` y `books_isbn`).

---

#### `BookAuthor`
- **Paquete:** `com.programacion.distribuida.authors.db`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/db/BookAuthor.java`

##### ¿Qué hace y cómo funciona?
Entidad JPA que modela la tabla de relación `books_authors` (qué autores pertenecen a qué ISBN de libro). Usa `BookAuthorId` como clave compuesta y enlaza el campo `author` con la entidad `Author` compartiendo la columna `authors_id`.

##### Anotaciones utilizadas
- **`@Entity`**: Marca la clase como entidad JPA.
- **`@Table(name = "books_authors")`**: Asocia la entidad con la tabla `books_authors`.
- **`@Getter` / `@Setter` / `@ToString`** (Lombok): Generan métodos de acceso y representación en texto.
- **`@EmbeddedId`**: Indica que el atributo `id` (`BookAuthorId`) es una clave primaria compuesta incrustada.
- **`@ManyToOne`**: Define una relación muchos-a-uno hacia `Author` (muchas filas de `books_authors` pueden apuntar al mismo autor).
- **`@MapsId("authorsId")`**: Vincula el atributo de relación `author` con el campo `authorsId` dentro de la clave compuesta `BookAuthorId`, evitando duplicar la columna de clave foránea.
- **`@JoinColumn(name = "authors_id")`**: Especifica la columna de clave foránea en `books_authors` que referencia a `authors.id`.

---

### 3. Capa de repositorio

#### `AuthorRepository`
- **Paquete:** `com.programacion.distribuida.authors.repo`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/repo/AuthorRepository.java`
- **Implementa:** `PanacheRepositoryBase<Author, Integer>`

##### ¿Qué hace y cómo funciona?
Encapsula el acceso a datos para `Author`. Al implementar `PanacheRepositoryBase<Author, Integer>`, hereda automáticamente métodos listos para usar (`listAll()`, `findByIdOptional(id)`, `persist(...)`, etc.) usando `Integer` como tipo de clave primaria.
Además define:
- **`findByBook(String isbn)`**: Ejecuta la consulta JPQL `select o.author from BookAuthor o where o.id.booksIsbn = ?1` para obtener todos los autores asociados a un libro por su ISBN.

##### Anotaciones utilizadas
- **`@ApplicationScoped`**: Define el repositorio como un bean CDI único para toda la aplicación, inyectable en otros componentes.
- **`@Transactional`**: Envuelve automáticamente cada método público del repositorio dentro de una transacción JTA de base de datos (hace *commit* si termina bien o *rollback* ante excepciones no comprobadas).

---

### 4. Capa REST (Endpoints)

#### `AuthorRest`
- **Paquete:** `com.programacion.distribuida.authors.rest`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/rest/AuthorRest.java`

##### ¿Qué hace y cómo funciona?
Expone la API HTTP de autores bajo `/authors` en formato JSON. Recibe `AuthorRepository` por inyección en constructor y lee `quarkus.http.port` en `servicePort`:
- **`GET /authors` (`getAll()`)**: Obtiene todos los autores y concatena ` (<puerto>)` al nombre de cada uno para identificar visualmente qué instancia del microservicio atendió la petición (muy útil al probar balanceo de carga con varias réplicas).
- **`GET /authors/{id}` (`getById(Integer id)`)**: Busca un autor por ID y responde `200 OK` con el JSON del autor, o `404 Not Found` si no existe.
- **`GET /authors/find/{isbn}` (`findByBook(String isbn)`)**: Retorna la lista de autores de un libro por ISBN, añadiendo igualmente ` (<puerto>)` al nombre. Este es el endpoint que consume el microservicio `app-books`.

##### Anotaciones utilizadas
- **`@Path("/authors")`**: Ruta base del recurso REST.
- **`@Produces(MediaType.APPLICATION_JSON)`**: Indica que las respuestas se serializan a JSON.
- **`@Consumes(MediaType.APPLICATION_JSON)`**: Indica que el recurso espera cuerpos de petición en JSON.
- **`@ConfigProperty(name = "quarkus.http.port")`**: Inyecta el puerto HTTP actual en `servicePort` (en Quarkus no es obligatorio añadir `@Inject` junto a `@ConfigProperty`).
- **`@Inject`**: Indica a CDI que use ese constructor para inyectar `AuthorRepository`.
- **`@GET`**: Mapea los métodos al verbo HTTP `GET`.
- **`@Path("/{id}")` / `@Path("/find/{isbn}")`**: Subrutas dinámicas relativas a `/authors`.
- **`@PathParam("id")` / `@PathParam("isbn")`**: Extrae los parámetros de la ruta URL.

---

#### `PingRest`
- **Paquete:** `com.programacion.distribuida.authors.rest`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/rest/PingRest.java`

##### ¿Qué hace y cómo funciona?
Expone un endpoint de verificación de salud simple: `GET /ping`, que responde `"pong"`. Consul invoca esta ruta periódicamente (cada 10 segundos) para comprobar que la instancia sigue viva.

##### Anotaciones utilizadas
- **`@Path("/ping")`**: Ruta del recurso.
- **`@GET`**: Responde a peticiones HTTP `GET`.

---

#### `TestConfigRest`
- **Paquete:** `com.programacion.distribuida.authors.rest`
- **Archivo:** `src/main/java/com/programacion/distribuida/authors/rest/TestConfigRest.java`

##### ¿Qué hace y cómo funciona?
Endpoint de pruebas y diagnóstico expuesto en `/config`:
- **`GET /config` (`test()`)**: Demuestra las dos formas de leer configuración en MicroProfile Config:
  1. **Por inyección**: mediante los campos `port` y `diAppName`.
  2. **Programáticamente**: mediante `ConfigProvider.getConfig()`, listando todas las fuentes de configuración ordenadas por su prioridad (`ordinal`) y leyendo valores obligatorios (`getValue`) y opcionales (`getOptionalValue`).
- **`GET /config/test2` (`test2()`)**: Usa `Vertx` y `ConsulClient` para consultar directamente el catálogo de Consul (`catalogServiceNodes("app-authors")`) e imprimir en consola los nodos, direcciones y puertos registrados.

##### Anotaciones utilizadas
- **`@Path("/config")`**: Ruta base del recurso.
- **`@ApplicationScoped`**: Mantiene una única instancia CDI de este recurso.
- **`@Inject`**: Inyecta dependencias (`Vertx`) y propiedades de configuración.
- **`@ConfigProperty`**: Inyecta `quarkus.http.port` (con valor por defecto `"8080"`) y `app.name`.
- **`@GET`** y **`@Path("/test2")`**: Definen los endpoints `GET /config` y `GET /config/test2`.

---

## Glosario completo de anotaciones del módulo

### CDI, Ciclo de vida y MicroProfile Config
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@ApplicationScoped` | `jakarta.enterprise.context` | Define que el bean CDI tiene una sola instancia compartida durante todo el ciclo de vida de la aplicación. |
| `@Inject` | `jakarta.inject` | Marca un campo o constructor para que el contenedor CDI (ArC en Quarkus) inyecte automáticamente la dependencia correspondiente. |
| `@ConfigProperty` | `org.eclipse.microprofile.config.inject` | Inyecta una propiedad desde las fuentes de configuración (`application.properties`, `microprofile-config.properties`, variables de entorno o argumentos `-D`). Permite definir un `defaultValue`. |
| `@PostConstruct` | `jakarta.annotation` | Ejecuta el método anotado automáticamente una vez que el bean fue instanciado y sus dependencias inyectadas. |
| `@Observes` | `jakarta.enterprise.event` | Suscribe un método a un evento del ciclo de vida de CDI/Quarkus (como `StartupEvent` o `ShutdownEvent`). |
| `@Transactional` | `jakarta.transaction` | Gestiona automáticamente los límites de una transacción de base de datos alrededor de los métodos de la clase o del método anotado. |

### JAX-RS / Quarkus REST
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Path` | `jakarta.ws.rs` | Asigna una ruta URI a una clase recurso o a un método específico. |
| `@GET` | `jakarta.ws.rs` | Asocia el método a peticiones HTTP `GET`. |
| `@Produces` | `jakarta.ws.rs` | Define el tipo MIME de la respuesta generada (p. ej. `MediaType.APPLICATION_JSON`). |
| `@Consumes` | `jakarta.ws.rs` | Define el tipo MIME que el recurso acepta en el cuerpo de la petición entrante. |
| `@PathParam` | `jakarta.ws.rs` | Extrae un parámetro dinámico de la URL (entre `{...}`) y lo pasa al parámetro del método. |

### JPA / Hibernate ORM
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Entity` | `jakarta.persistence` | Marca una clase Java como entidad persistente asociada a una tabla de base de datos. |
| `@Table` | `jakarta.persistence` | Especifica el nombre de la tabla en la base de datos para una entidad. |
| `@Id` | `jakarta.persistence` | Declara el campo que actúa como clave primaria simple de la entidad. |
| `@GeneratedValue` | `jakarta.persistence` | Configura la estrategia de generación automática de la clave primaria (`GenerationType.IDENTITY` usa la columna serial/identity de la BD). |
| `@Embeddable` | `jakarta.persistence` | Declara una clase cuyos campos se incrustan en la tabla de otra entidad (frecuente para claves compuestas). |
| `@EmbeddedId` | `jakarta.persistence` | Indica que la clave primaria de la entidad es una clase compuesta anotada con `@Embeddable`. |
| `@Column` | `jakarta.persistence` | Personaliza el mapeo de un atributo hacia una columna específica de la tabla (por ejemplo, su `name`). |
| `@ManyToOne` | `jakarta.persistence` | Define una asociación relacional muchos-a-uno hacia otra entidad. |
| `@MapsId` | `jakarta.persistence` | Indica que una relación `@ManyToOne` (o `@OneToOne`) mapea uno de los campos de la clave compuesta (`@EmbeddedId`). |
| `@JoinColumn` | `jakarta.persistence` | Especifica el nombre de la columna de clave foránea que materializa una relación JPA. |

### Lombok
| Anotación | Paquete | ¿Qué hace? |
| :--- | :--- | :--- |
| `@Getter` | `lombok` | Genera automáticamente métodos `getX()` para todos los campos de la clase. |
| `@Setter` | `lombok` | Genera automáticamente métodos `setX(...)` para los campos no `final`. |
| `@ToString` | `lombok` | Genera automáticamente el método `toString()` con el nombre de la clase y sus campos. |
| `@EqualsAndHashCode` | `lombok` | Genera automáticamente `equals()` y `hashCode()` basándose en los campos de la clase (esencial para claves compuestas `@Embeddable`). |
