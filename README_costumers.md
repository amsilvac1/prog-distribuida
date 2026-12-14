# Módulo `app-customers`

## Descripción general

`app-customers` es un microservicio desarrollado con **Quarkus 4.0.2** (Java 25, Gradle + Kotlin DSL) encargado de gestionar **clientes** (`customer`), **órdenes de compra** (`purchaseorder`) y **ítems de pedido** (`lineitem`) en PostgreSQL (`books-db`), enriqueciendo cada ítem con los datos del libro y sus autores obtenidos de forma remota desde `app-books`.

Implementa todos los patrones de diseño Cloud Native vistos en clase:
- **API REST en JSON** con Quarkus REST + JSON-B (puerto por defecto `8090`).
- **Configuración externalizada** con **MicroProfile Config** (`application.properties`, `META-INF/microprofile-config.properties`, `@ConfigProperty` y `ConfigProvider`).
- **Persistencia ORM** con Hibernate ORM + Panache (`Customer`, `PurchaseOrder`, `LineItem`, `LineItemId`) y migraciones automáticas con **Flyway** (`flyway_schema_history_customers`).
- **Registro dinámico y Health Checks** en **Consul** mediante `Vert.x Consul Client` (`CustomersLifecycle` + `GET /ping`).
- **Balanceo de carga en el cliente** con **SmallRye Stork** (`stork-service-discovery-consul` + estrategia `round-robin` sobre `app-books`).
- **Cliente REST declarativo y programático** con **MicroProfile REST Client** (`BookRestClient` con `baseUri = "stork://books-api"` y `RestClientConfig`).

---

## Esquema de base de datos (`customers`)

Migración Flyway: [V1.0.1__crear-tablas-customers.sql](src/main/resources/db/migration/V1.0.1__crear-tablas-customers.sql)

- **`customer`**: `id` (PK), `name`, `email`, `version` (`@Version` para concurrencia optimista).
- **`purchaseorder`**: `id` (PK), `customer_id` (FK → `customer.id`), `placedon`, `deliveredon`, `status`, `total`.
- **`lineitem`**: clave compuesta `(order_id, idx)` (`@EmbeddedId` + `@MapsId`), `book_isbn` (enlace lógico al microservicio `app-books`), `quantity`.

---

## Estructura de paquetes

| Paquete | Clases | Rol |
| :--- | :--- | :--- |
| `com.programacion.distribuida.customers` | `CustomersLifecycle` | Registro y baja automática en Consul (`StartupEvent` / `ShutdownEvent`) + health check `/ping`. |
| `...customers.db` | `Customer`, `PurchaseOrder`, `LineItem`, `LineItemId` | Entidades JPA mapeadas a `customer`, `purchaseorder` y `lineitem`. |
| `...customers.repo` | `CustomerRepository`, `PurchaseOrderRepository` | Repositorios Panache (`PanacheRepositoryBase`). |
| `...customers.dtos` | `CustomerDto`, `PurchaseOrderDto`, `LineItemDto`, `BookDto`, `AuthorDto` | Contratos JSON de salida y deserialización de respuestas remotas. |
| `...customers.clients` | `BookRestClient` | Cliente REST declarativo hacia `stork://books-api` (`app-books`). |
| `...customers.config` | `RestClientConfig` | Productor CDI (`@Produces`) con `RestClientBuilder` leyendo `app.books.url`. |
| `...customers.services` | `CustomerService`, `CustomerServiceImpl`, `PurchaseOrderService`, `PurchaseOrderServiceImpl` | Lógica de negocio y enriquecimiento remoto de `lineitem` con `BookRestClient`. |
| `...customers.rest` | `CustomerRest`, `PurchaseOrderRest`, `PingRest`, `TestConfigRest` | Endpoints REST, health check `/ping`, prueba de Stork y prueba de MicroProfile Config. |

---

## Endpoints principales

- `GET /customers` — Lista todos los clientes con sus órdenes e ítems enriquecidos con libros y autores.
- `GET /customers/{id}` — Obtiene un cliente por ID (`200 OK` / `404 Not Found`).
- `GET /customers/{id}/orders` — Lista las órdenes de compra de un cliente.
- `POST /customers` — Crea un nuevo cliente (`201 Created`).
- `GET /customers/test` — Inspecciona SmallRye Stork e imprime la instancia de `books-api` elegida por el balanceador.
- `GET /orders` — Lista todas las órdenes con sus ítems enriquecidos desde `app-books`.
- `GET /orders/{id}` — Obtiene una orden por ID.
- `GET /orders/customer/{customerId}` — Lista las órdenes de un cliente específico.
- `GET /ping` — Health check (`pong`) consultado por Consul cada `10s`.
- `GET /config` — Muestra las fuentes de MicroProfile Config por ordinal y sus valores activos.
- `GET /config/consul` — Consulta directamente el catálogo de Consul para `app-books`.

---

## Ejecución en Windows (PowerShell)

```powershell
cd "c:\Users\angel\OneDrive\Desktop\10mo semestre\programacion-distribuida\code\prog-distribuida"

# Modo desarrollo
.\gradlew.bat :app-customers:quarkusDev

# O empaquetado (varias instancias)
.\gradlew.bat :app-customers:quarkusBuild
java "-Dquarkus.http.port=8090" -jar app-customers\build\quarkus-app\quarkus-run.jar
java "-Dquarkus.http.port=8091" -jar app-customers\build\quarkus-app\quarkus-run.jar
```
