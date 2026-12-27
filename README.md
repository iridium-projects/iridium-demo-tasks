# Iridium Demo — Task Manager API

A full-featured REST API example built with **Iridium** ("Hardwired Java"), showcasing compile-time dependency injection, typed configuration, validation, JSON/XML serialization, middleware, in-process events, OpenAPI documentation, and Actuator health & metrics.

## Features Demonstrated

- **Compile-time DI** (`@Component`, constructor injection, generated `BeanRegistrarGenerated`)
- **Configuration** (`@ConfigurationProperties("tasks")` + `@Default` + `application.yml`)
- **HTTP Routing & Binding** (`@RestController`, `@GET`, `@POST`, `@PUT`, `@PATCH`, `@DELETE`, `@PathVariable`, `@RequestParam`, `@RequestBody`)
- **Validation & Sanitization** (`@Valid`, `@NotBlank`, `@Size`, `@Min`, `@Pattern`, `@EscapeHtml`)
- **JSON & XML Serialization** (`@Serializable({ JSON, XML })` + `@Produces(ResponseType.XML)`)
- **Middleware** (`RequestLoggingMiddlewareHandler` adding `X-Request-Id` and `X-Response-Time-Ms`)
- **In-Process Events** (`@Event` `TaskChangedEvent`, `EventBus`, `@Subscribe` `TaskAuditListener`)
- **OpenAPI & Swagger UI** (`@OpenApiTag`, `@OpenApi`, served at `/api-docs` and `/api-docs/openapi.json`)
- **Actuator** (`/actuator/health` enabled by default plus custom `TaskStoreHealthIndicatorHandler`; `/actuator/info` and `/actuator/metrics` are disabled by default and opt-in via `iridium.actuator.info-enabled=true` and `iridium.actuator.metrics-enabled=true`)

## Requirements

- Java 25
- Gradle 9 (wrapper included)

## Running

```bash
./gradlew run
```

Or build and run the fat JAR:

```bash
./gradlew shadowJar
java -jar build/libs/iridium-demo-tasks-0.1.0.jar
```

Run tests:

```bash
./gradlew test
```

## Example Requests

```bash
# List tasks (JSON)
curl -i "http://localhost:8080/api/tasks"

# Filter tasks by completion status and priority
curl "http://localhost:8080/api/tasks?completed=false&priority=HIGH"

# List tasks as XML
curl -i "http://localhost:8080/api/tasks/xml"

# Create a task
curl -i -X POST "http://localhost:8080/api/tasks" \
  -H "Content-Type: application/json" \
  -d '{"title":"Try Iridium","description":"Build a fast Java 25 API","priority":"HIGH"}'

# Trigger validation errors (400 Bad Request)
curl -i -X POST "http://localhost:8080/api/tasks" \
  -H "Content-Type: application/json" \
  -d '{"title":"x","priority":"INVALID"}'

# Update a task
curl -i -X PUT "http://localhost:8080/api/tasks" \
  -H "Content-Type: application/json" \
  -d '{"id":1,"title":"Explore Iridium DI","description":"Completed!","priority":"HIGH","completed":false}'

# Mark a task completed
curl -i -X PATCH "http://localhost:8080/api/tasks/1/complete"

# Delete a task
curl -i -X DELETE "http://localhost:8080/api/tasks/1"

# Inspect async audit log (populated via EventBus)
curl "http://localhost:8080/api/audit"

# Actuator health (enabled by default)
curl "http://localhost:8080/actuator/health"

# Optional actuator endpoints (disabled by default; enable with
# iridium.actuator.info-enabled=true and iridium.actuator.metrics-enabled=true)
curl "http://localhost:8080/actuator/info"
curl "http://localhost:8080/actuator/metrics"

# OpenAPI spec & Swagger UI
curl "http://localhost:8080/api-docs/openapi.json"
# Open http://localhost:8080/api-docs in your browser
```
