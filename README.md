MOHAMMED SULIMAN ROSHID W1991127

# Smart Campus Sensor & Room Management API

A RESTful API built with JAX-RS (Jersey) and Grizzly for managing campus rooms, sensors, and sensor readings as part of the university's "Smart Campus" initiative.

## API Design Overview

This API follows RESTful principles and is structured around three core resources:

- **Rooms** — Physical campus locations (e.g., lecture halls, libraries) managed at `/api/v1/rooms`
- **Sensors** — Hardware devices (temperature, CO2, occupancy) deployed in rooms, managed at `/api/v1/sensors`
- **Sensor Readings** — Historical measurement logs accessed as a sub-resource at `/api/v1/sensors/{sensorId}/readings`

All data is stored in-memory using thread-safe `ConcurrentHashMap` structures. The API enforces referential integrity between resources, uses custom exception mappers for consistent JSON error responses, and logs all requests and responses through a JAX-RS filter.

### Technology Stack

- **JAX-RS Implementation:** Jersey 2.41
- **Embedded Server:** Grizzly HTTP Server
- **JSON Serialization:** Jackson (via jersey-media-json-jackson)
- **Build Tool:** Apache Maven
- **Java Version:** 11+

## How to Build and Run

### Prerequisites

- Java 11 or higher installed (`java -version` to check)
- Apache Maven installed (`mvn -version` to check)

### Steps

1. Clone the repository:
```bash
git clone https://github.com/SulimanRoshid/smart-campus-api.git
cd smart-campus-api
```

2. Build the project:
```bash
mvn clean compile
```

3. Run the server:
```bash
mvn exec:java
```

4. The server starts at `http://localhost:8080/api/v1/`. You should see:
```
Smart Campus API started at http://localhost:8080/api/v1/
Press Enter to stop the server...
```

5. To stop the server, press Enter in the terminal.

## Sample curl Commands

### 1. Discovery Endpoint
```bash
curl -s http://localhost:8080/api/v1/ | python3 -m json.tool
```

### 2. Create a Room
```bash
curl -s -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id": "LIB-301", "name": "Library Quiet Study", "capacity": 40}' | python3 -m json.tool
```

### 3. Create a Sensor (linked to the room above)
```bash
curl -s -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id": "TEMP-001", "type": "Temperature", "status": "ACTIVE", "currentValue": 0.0, "roomId": "LIB-301"}' | python3 -m json.tool
```

### 4. Post a Sensor Reading (sub-resource)
```bash
curl -s -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value": 22.5}' | python3 -m json.tool
```

### 5. Get Sensors Filtered by Type
```bash
curl -s "http://localhost:8080/api/v1/sensors?type=Temperature" | python3 -m json.tool
```

### 6. Attempt to Delete a Room with Active Sensors (triggers 409)
```bash
curl -s -X DELETE http://localhost:8080/api/v1/rooms/LIB-301 | python3 -m json.tool
```

### 7. Attempt to Register a Sensor with a Non-Existent Room (triggers 422)
```bash
curl -s -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id": "CO2-999", "type": "CO2", "status": "ACTIVE", "currentValue": 0.0, "roomId": "FAKE-ROOM"}' | python3 -m json.tool
```

---

## Conceptual Report

### Part 1, Task 1.1 — Default Lifecycle of a JAX-RS Resource Class

By default, JAX-RS resource classes follow a **per-request lifecycle**. This means the JAX-RS runtime creates a brand-new instance of the resource class for every incoming HTTP request. Once the request has been processed and the response sent, that instance is discarded and eligible for garbage collection.

This architectural decision has a direct impact on how in-memory data is managed. Because each request gets its own object instance, any data stored as an instance field on the resource class would be lost between requests. If a room were added via a POST and stored in an instance-level `HashMap`, it would vanish by the time a subsequent GET request created a new resource instance.

To solve this, the data structures that hold application state must exist outside the resource class lifecycle. In this project, a **singleton `DataStore` class** is used. This class is instantiated once and accessed through a static `getInstance()` method. It holds `ConcurrentHashMap` collections for rooms, sensors, and readings. Since multiple requests can arrive simultaneously — each on its own resource instance — the use of `ConcurrentHashMap` provides thread-safe access to the shared data without requiring explicit synchronized blocks for basic read and write operations. This prevents race conditions such as two concurrent POST requests overwriting each other's data.

### Part 1, Task 1.2 — HATEOAS and Hypermedia in REST

HATEOAS (Hypermedia as the Engine of Application State) is considered a hallmark of advanced RESTful design because it allows API responses to include navigational links that tell the client what actions are available and where related resources can be found. Instead of the client needing prior knowledge of every endpoint URL, the server provides this information dynamically within each response.

This benefits client developers in several important ways. First, it **reduces coupling** between the client and server. If the server restructures its URL paths, the client can simply follow the updated links rather than breaking because it had hardcoded the old paths. Second, it makes the API **self-documenting**. A developer exploring the API can follow links from the root discovery endpoint to understand the full resource hierarchy without needing to consult external documentation. Third, it improves **discoverability** — clients can navigate the API in the same way a user navigates a website by clicking links, which makes the API more intuitive and resilient to change.

### Part 2, Task 2.1 — Returning IDs vs Full Objects in a Collection

When returning a list of rooms, there is a trade-off between returning only the room IDs and returning the full room objects.

Returning **only IDs** reduces the size of the JSON payload significantly, which saves **network bandwidth**. This is beneficial when the collection is large and the client only needs to know which rooms exist before selectively fetching details. However, it forces the client to make an additional HTTP request for every room it wants to inspect, which increases **client-side processing complexity** and the total number of round-trips to the server.

Returning **full objects** means the client receives all the data it needs in a single request. This minimises round-trip latency and simplifies client logic. The downside is that for very large collections, the response payload can become heavy, consuming more bandwidth and taking longer to parse. In this project, full room objects are returned because the dataset is stored in-memory and is expected to remain reasonably small, making the convenience of complete data in one call the better choice.

### Part 2, Task 2.2 — Idempotency of the DELETE Operation

Yes, the DELETE operation in this implementation is **idempotent**. Idempotency means that making the same request multiple times produces the same outcome on the server as making it once.

When a client sends a DELETE request for a room that exists, the room is removed and the server returns `204 No Content`. If the client mistakenly sends the exact same DELETE request again, the room is no longer present in the data store. Rather than returning an error, the method detects that the room does not exist and still returns `204 No Content`. The server state after the first DELETE and after any number of repeated DELETEs is identical — the room is gone. No error is thrown and no side effects occur on subsequent calls. This behaviour aligns with the HTTP specification's expectation that DELETE should be idempotent.

### Part 3, Task 3.1 — Consequences of Sending Non-JSON Data with @Consumes

The `@Consumes(MediaType.APPLICATION_JSON)` annotation explicitly declares that the POST method only accepts request bodies formatted as `application/json`. If a client sends data with a different `Content-Type` header, such as `text/plain` or `application/xml`, the JAX-RS runtime intercepts the request before it ever reaches the resource method.

The framework checks the `Content-Type` header against the media types declared in `@Consumes`. When there is a mismatch, JAX-RS automatically returns an **HTTP 415 Unsupported Media Type** response. The resource method code is never executed, and the developer does not need to write any manual validation logic for this scenario. This is a powerful example of how JAX-RS uses annotations to enforce API contracts declaratively, reducing boilerplate code and ensuring consistent behaviour across all endpoints.

### Part 3, Task 3.2 — @QueryParam vs Path-Based Filtering

The query parameter approach (`/api/v1/sensors?type=CO2`) is generally considered superior to the path-based approach (`/api/v1/sensors/type/CO2`) for filtering and searching collections.

The key reason is that **query parameters are optional by nature**. A client can call `/api/v1/sensors` to get all sensors, or append `?type=CO2` to filter them. The same endpoint serves both purposes. With the path-based approach, `/api/v1/sensors/type/CO2` creates a separate URL structure that implies a distinct resource, when in reality it is just a filtered view of the same collection.

Additionally, query parameters **compose naturally**. If filtering by multiple criteria were needed in the future (e.g., `?type=CO2&status=ACTIVE`), query parameters simply stack together. A path-based approach would require increasingly complex and rigid URL structures like `/api/v1/sensors/type/CO2/status/ACTIVE`, which becomes unwieldy. Query parameters also align better with **REST conventions**, where the path identifies a resource and query parameters modify the representation or subset of that resource that is returned.

### Part 4, Task 4.1 — Benefits of the Sub-Resource Locator Pattern

The Sub-Resource Locator pattern provides significant architectural benefits for managing complexity in large APIs. Instead of defining every nested path such as `/sensors/{id}/readings` and `/sensors/{id}/readings/{rid}` inside a single monolithic controller class, the pattern delegates responsibility to a dedicated sub-resource class.

In this project, the `SensorResource` class contains a locator method annotated with `@Path("{sensorId}/readings")` but with no HTTP method annotation. This method validates that the sensor exists and then returns an instance of `SensorReadingResource`, which handles all reading-related operations. This **separation of concerns** means that each class focuses on a single resource and its logic, making the codebase easier to read, test, and maintain.

As an API grows, the benefits become even more pronounced. New sub-resources can be introduced by simply creating new classes and adding locator methods, without modifying or inflating the parent resource class. Each sub-resource can also be tested in isolation. This approach mirrors the physical data model — a sensor contains readings — making the code structure intuitive and self-documenting.

### Part 5, Task 5.2 — Why HTTP 422 Over 404 for Missing References

HTTP 422 (Unprocessable Entity) is considered more semantically accurate than a standard 404 when the issue is a missing reference inside a valid JSON payload. The distinction comes down to what is actually "not found."

A **404 Not Found** response means the resource identified by the request URL does not exist. For example, `GET /api/v1/rooms/FAKE-ID` should return 404 because the client is trying to access a room that is not there. However, when a client sends `POST /api/v1/sensors` with a JSON body containing `"roomId": "FAKE-ROOM"`, the request URL (`/api/v1/sensors`) is perfectly valid and the endpoint exists.

**422 Unprocessable Entity** signals that the server understands the request, the syntax of the JSON is correct, and the content type is valid, but the **semantic content** of the payload is invalid — specifically, it references a room that does not exist. This gives the client a much clearer indication that the problem lies within the data they submitted, not with the URL they targeted. It separates "I cannot find the endpoint you requested" (404) from "your request body contains invalid references" (422).

### Part 5, Task 5.4 — Security Risks of Exposing Stack Traces

Exposing internal Java stack traces to external API consumers poses several serious cybersecurity risks. A stack trace reveals the internal architecture of the application, which an attacker can exploit.

Specifically, stack traces can expose: **fully qualified class names** (revealing the package structure and framework being used), **method names** (showing internal business logic flow), **line numbers** (pinpointing exact code locations), **library and framework versions** (allowing attackers to search for known vulnerabilities in those specific versions), and **file paths** (revealing the server's directory structure and operating system).

With this information, an attacker can craft targeted exploits. For example, knowing that the application uses a specific version of a library with a known CVE (Common Vulnerabilities and Exposures) allows them to attempt that exact exploit. Knowing internal method names and class structures can help in crafting injection attacks or understanding how to bypass validation logic. The global catch-all `ExceptionMapper<Throwable>` implemented in this project prevents any of this information from leaking by returning a generic error message to the client while logging the full details server-side for debugging purposes.

### Part 5, Task 5.5 — JAX-RS Filters vs Manual Logging

Using JAX-RS filters for cross-cutting concerns like logging is far superior to manually inserting `Logger.info()` statements inside every resource method.

The primary advantage is **separation of concerns**. Logging is not business logic — it is an infrastructure concern that applies uniformly across all endpoints. By implementing `ContainerRequestFilter` and `ContainerResponseFilter`, the logging logic is written once in a single class and automatically applied to every request and response that passes through the JAX-RS runtime. This eliminates the risk of a developer forgetting to add logging to a new endpoint.

It also improves **maintainability**. If the logging format needs to change — for example, adding a timestamp or correlation ID — the change is made in one place rather than across dozens of resource methods. Filters also execute **outside the resource method lifecycle**, which means they capture the request before any business logic runs and the response after it completes, providing a complete and consistent audit trail. Manual logging scattered throughout resource methods would be inconsistent, error-prone, and would clutter the business logic code with infrastructure concerns.
