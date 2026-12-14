# Módulo `web02`

## Descripción general

`web02` es una aplicación **Java SE autónoma** (`id("application")` en `build.gradle.kts`) que expone un servicio REST con **Jakarta REST (JAX-RS)** sin depender de un servidor de aplicaciones externo.

Para lograrlo utiliza **RESTEasy** (`resteasy-core`) junto con el servidor HTTP embebido **Undertow** (`resteasy-undertow`), arrancado mediante la API estándar `SeBootstrap` de Jakarta REST.

---

## Estructura de clases

### 1. `Web02Main`
- **Paquete:** `com.prog.web02`
- **Archivo:** `src/main/java/com/prog/web02/Web02Main.java`

#### ¿Qué hace y cómo funciona?
Es el punto de entrada de la aplicación y se encarga de inicializar y mantener activo el servidor HTTP embebido:
1. Construye un objeto `SeBootstrap.Configuration` definiendo:
   - `host("0.0.0.0")` (escucha en todas las interfaces de red).
   - `port(8080)` (puerto HTTP).
   - `protocol("http")`.
2. Llama a `SeBootstrap.start(MiAplicacionRest.class, config)`, que inicia el servidor de forma asíncrona (`CompletionStage`).
3. Cuando el servidor arranca (`thenAccept`), imprime la instancia y la URI base resultante; si ocurre algún fallo (`exceptionally`), imprime la traza de la excepción.
4. Ejecuta `Thread.currentThread().join()` para bloquear el hilo principal indefinidamente y evitar que la JVM finalice mientras el servidor atiende peticiones.

#### Anotaciones utilizadas
- Ninguna.

---

### 2. `MiAplicacionRest`
- **Paquete:** `com.prog.web02`
- **Archivo:** `src/main/java/com/prog/web02/MiAplicacionRest.java`
- **Herencia:** Extiende `jakarta.ws.rs.core.Application`.

#### ¿Qué hace y cómo funciona?
Configura la aplicación JAX-RS que será cargada por `SeBootstrap`.
- Define la ruta base `/api`.
- Sobrescribe `getClasses()` devolviendo `Set.of(HolaRest.class)` para registrar de forma explícita los recursos REST disponibles, ya que en entornos Java SE embebidos no siempre hay escaneo automático de classpath como en un servidor Jakarta EE completo.

#### Anotaciones utilizadas
- **`@ApplicationPath("/api")`**: Establece `/api` como prefijo de ruta de los endpoints REST.
- **`@Override`**: Indica al compilador que `getClasses()` sobrescribe un método definido en la clase padre `Application`.

---

### 3. `HolaRest`
- **Paquete:** `com.prog.web02`
- **Archivo:** `src/main/java/com/prog/web02/HolaRest.java`

#### ¿Qué hace y cómo funciona?
Recurso REST que atiende peticiones `GET` en `http://localhost:8080/api/hola/{name}`:
- **`hola(String name)`**: Toma el nombre pasado en la ruta y retorna en texto plano `"hola <name> -<fecha y hora actual>"`.

#### Anotaciones utilizadas
- **`@Path("/hola")`** (en la clase): Define el prefijo del recurso.
- **`@GET`**: Indica que responde a peticiones HTTP `GET`.
- **`@Path("/{name}")`** (en el método): Define el parámetro dinámico en la URL.
- **`@Produces("text/plain")`**: Declara que la respuesta se entrega como texto plano.
- **`@PathParam("name")`**: Inyecta el valor de `{name}` desde la URL en el parámetro del método.

---

### 4. `Main`
- **Paquete:** `org.example`
- **Archivo:** `src/main/java/org/example/Main.java`

#### ¿Qué hace y cómo funciona?
Clase plantilla generada automáticamente por IntelliJ IDEA que imprime un saludo y un ciclo del `1` al `5` en consola. No forma parte del servidor REST y no tiene anotaciones.

---

## Glosario de anotaciones del módulo

| Anotación | Paquete | Nivel | ¿Qué hace? |
| :--- | :--- | :--- | :--- |
| `@ApplicationPath` | `jakarta.ws.rs` | Clase | Define la URI raíz que precede a todos los recursos REST de la clase `Application`. |
| `@Override` | `java.lang` | Método | Anotación estándar de Java que verifica en tiempo de compilación que el método sobrescribe correctamente uno de la superclase o interfaz. |
| `@Path` | `jakarta.ws.rs` | Clase / Método | Asocia una clase o método a un segmento de ruta URI (fijo o parametrizado). |
| `@GET` | `jakarta.ws.rs` | Método | Asocia el método al verbo HTTP `GET`. |
| `@Produces` | `jakarta.ws.rs` | Clase / Método | Especifica el tipo MIME (`Content-Type`) devuelto por el endpoint. |
| `@PathParam` | `jakarta.ws.rs` | Parámetro | Vincula una variable de la ruta URI con un parámetro del método Java. |
