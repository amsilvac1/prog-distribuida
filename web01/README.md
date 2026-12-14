# Módulo `web01`

## Descripción general

`web01` es una aplicación web Java tradicional empaquetada como archivo **WAR** (`id("war")` en `build.gradle.kts`) que utiliza **Jakarta RESTful Web Services (JAX-RS 4.0)** para exponer un servicio REST básico.

A diferencia de aplicaciones con servidor embebido, este módulo declara `jakarta.ws.rs-api` con alcance `compileOnly`, ya que está pensado para desplegarse en un **servidor de aplicaciones Jakarta EE externo** (como WildFly, Payara o OpenLiberty), el cual provee la implementación de JAX-RS en tiempo de ejecución. Además incluye una página estática de bienvenida en `src/main/webapp/index.html`.

---

## Estructura de clases

### 1. `MiAplicationRest`
- **Paquete:** `com.prog.web01`
- **Archivo:** `src/main/java/com/prog/web01/MiAplicationRest.java`
- **Herencia:** Extiende `jakarta.ws.rs.core.Application`.

#### ¿Qué hace y cómo funciona?
Es la clase de configuración principal de JAX-RS. Al extender `Application` y anotarse con `@ApplicationPath("/api")`, le indica al servidor de aplicaciones que habilite el motor JAX-RS y publique todos los endpoints REST bajo el prefijo `/api`.

Al no sobrescribir el método `getClasses()`, el contenedor realiza un **escaneo automático** del archivo `.war` y registra todas las clases anotadas con `@Path` (como `HolaRest`).

#### Anotaciones utilizadas
- **`@ApplicationPath("/api")`**: Define la ruta base (URI raíz) para todos los recursos JAX-RS de esta aplicación.

---

### 2. `HolaRest`
- **Paquete:** `com.prog.web01`
- **Archivo:** `src/main/java/com/prog/web01/HolaRest.java`

#### ¿Qué hace y cómo funciona?
Es el recurso REST que atiende las peticiones HTTP de saludo:
- **`hola(String name)`**: Responde a peticiones `GET` en la ruta completa `/<context-root>/api/hola/{name}`. Recibe el parámetro `name` desde la URL y devuelve una cadena en texto plano con el formato `"Hola <name> - <fecha y hora actual>"` usando `LocalDateTime.now()`.

#### Anotaciones utilizadas
- **`@Path("/hola")`** (en la clase): Asocia esta clase al segmento de ruta `/hola` (relativo a `/api`).
- **`@GET`** (en el método): Indica que el método responde a peticiones HTTP `GET`.
- **`@Path("/{name}")`** (en el método): Añade un segmento dinámico `{name}` a la ruta de la clase, formando `/api/hola/{name}`.
- **`@Produces("text/plain")`**: Especifica que el cuerpo de la respuesta HTTP tendrá el tipo MIME `text/plain` (texto plano).
- **`@PathParam("name")`**: Extrae el valor del segmento `{name}` de la URL y lo inyecta en el parámetro `name` del método Java.

---

### 3. `MyClassTest` (en `com.prog.web01` y `com.programacion.web01`)
- **Archivos:**
  - `src/main/java/com/prog/web01/MyClassTest.java`
  - `src/main/java/com/programacion/web01/MyClassTest.java`

#### ¿Qué hacen y cómo funcionan?
Son dos clases auxiliares/de prueba vacías que solo contienen un método `static void main()` (sintaxis compacta de entrada de Java 25). No participan en el servicio REST ni tienen anotaciones.

---

### 4. `Main`
- **Paquete:** `org.example`
- **Archivo:** `src/main/java/org/example/Main.java`

#### ¿Qué hace y cómo funciona?
Es la clase plantilla generada por defecto al crear un proyecto en IntelliJ IDEA. Su método `static void main()` imprime un mensaje de bienvenida y los números del `1` al `5` utilizando `IO.println(...)` (API simplificada de entrada/salida de Java 25). No participa en el despliegue web ni contiene anotaciones.

---

## Glosario de anotaciones del módulo

| Anotación | Paquete | Nivel | ¿Qué hace? |
| :--- | :--- | :--- | :--- |
| `@ApplicationPath` | `jakarta.ws.rs` | Clase | Activa JAX-RS en una subclase de `Application` y fija el prefijo de URL común para todos sus recursos REST. |
| `@Path` | `jakarta.ws.rs` | Clase / Método | Mapea una clase o un método a una ruta URI relativa. Permite definir parámetros de ruta entre llaves, como `{name}`. |
| `@GET` | `jakarta.ws.rs` | Método | Vincula el método anotado con el verbo HTTP `GET` (consultas/lecturas). |
| `@Produces` | `jakarta.ws.rs` | Clase / Método | Declara el/los tipos MIME (`Content-Type`) que el endpoint devuelve al cliente (por ejemplo, `text/plain`). |
| `@PathParam` | `jakarta.ws.rs` | Parámetro | Enlaza un segmento variable definido en `@Path` (como `{name}`) con un parámetro del método Java. |
