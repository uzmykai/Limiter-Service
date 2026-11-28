# Limiter-Service

Limiter-Service enforces per-IP HTTP request limits in its Spring Boot servlet
filter. Requests within quota proceed to the application. Requests over quota
receive HTTP 429 with a `Retry-After` header in whole seconds.

## Run locally

Use JDK 17 or newer and Maven.

```sh
mvn test
mvn org.springframework.boot:spring-boot-maven-plugin:3.1.2:run
```

The application defaults to port 8080 and uses an embedded in-memory H2 database
for local development. The default quota is 100 requests per five seconds per
IP. Override it with `LIMITER_DEFAULT_MAX_REQUESTS` and
`LIMITER_DEFAULT_WINDOW_SECONDS`, both positive integers.

## Configure policies

Management endpoints are under `/api/v1/uz`.

- POST to `/rule` with `name`, `description`, `status`, `max_request`, and
  `max_seconds_per_request`. Set `category` to `DEFAULT` for a shared policy
  applied independently to each IP, or omit it to create a custom rule.
- POST to `/client` with `ipAddress` and `status`, then POST to `/client-rule`
  with the returned `clientId`, a `ruleId`, and `status`.
- Use `active` or `inactive` for status. GET each resource's `/all` endpoint
  to list its records. PUT a rule or assignment with its `id` to update it,
  or PUT a client with its `ipAddress` to update its status.

Active rules assigned to active clients take precedence over defaults. If no
assigned rule applies, all active default rules apply. The configured fallback
applies when neither exists. A request must fit every applicable rule's fixed
window. Each window starts with the first accepted request and resets after the
rule's duration.

Counters are local to each process and reset on restart. The filter uses the
servlet peer address. Behind a reverse proxy, configure trusted client IP
handling at the server boundary. The filter protects endpoints in this
application, including management routes. Keep management routes behind a
trusted network or access control before exposing the service publicly.
