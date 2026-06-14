# AsyncAPI Generator — Gradle Plugin

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.talismanovit.asyncapi-generator)](https://plugins.gradle.org/plugin/io.github.talismanovit.asyncapi-generator)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

Generates **Spring Kafka** `@KafkaListener` consumers and `KafkaTemplate` producers directly from an **AsyncAPI 3.x** specification.

- **Pure JVM** — no Node.js, npm, or pip required
- **Incremental** — only regenerates when the spec changes
- **Lombok-friendly** — models get `@Data @Builder` out of the box (opt-out available)
- Supports AsyncAPI `3.0.0` format

---

## Quick Start

### 1. Apply the plugin

**`settings.gradle`**
```groovy
plugins {
    id 'io.github.talismanovit.asyncapi-generator' version '1.0.0'
}
```

**`build.gradle`**
```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.x.x'  // or 4.x
    id 'io.spring.dependency-management' version '1.1.x'
    id 'io.github.talismanovit.asyncapi-generator' version '1.0.0'
}

dependencies {
    implementation 'org.springframework.kafka:spring-kafka'
    implementation 'com.fasterxml.jackson.core:jackson-databind'
    compileOnly 'org.projectlombok:lombok'           // only if useLombok = true
    annotationProcessor 'org.projectlombok:lombok'
}
```

### 2. Write your AsyncAPI spec

Place the file at `src/main/resources/asyncapi.yaml` (default location):

```yaml
asyncapi: 3.0.0
info:
  title: My Event API
  version: 1.0.0

channels:
  userSignedUp:
    address: user.signed-up
    messages:
      userSignedUp:
        $ref: '#/components/messages/UserSignedUp'

operations:
  onUserSignedUp:
    action: receive          # → generates @KafkaListener consumer
    channel:
      $ref: '#/channels/userSignedUp'

  sendWelcomeEmail:
    action: send             # → generates KafkaTemplate producer
    channel:
      $ref: '#/channels/userSignedUp'

components:
  messages:
    UserSignedUp:
      title: User Signed Up
      payload:
        type: object
        properties:
          userId:
            type: string
            format: uuid
          email:
            type: string
          createdAt:
            type: string
            format: date-time
```

### 3. Build

```bash
./gradlew build
```

Generation runs automatically before `compileJava`. On a clean build you will see:

```
> Task :generateAsyncApiSources
AsyncAPI Generator: parsing asyncapi.yaml
AsyncAPI Generator: generated 5 file(s) into build/generated/sources/asyncapi/main/java
```

---

## What Gets Generated

For the spec above, the plugin creates:

| File | Description |
|---|---|
| `model/Usersignedup.java` | `@Data @Builder` POJO with all payload fields |
| `api/UsersignedupConsumer.java` | `@Component` with `@KafkaListener` — fill in your logic |
| `api/UsersignedupProducer.java` | `@Component` with typed `send(message)` and `send(key, message)` |
| `KafkaTopics.java` | `public static final String USER_SIGNED_UP = "user.signed-up"` |
| `config/AsyncApiKafkaConfig.java` | `@Configuration` with producer/consumer factory beans (optional) |

All files land in `build/generated/sources/asyncapi/main/java/` under the configured `basePackage`.

---

## Configuration

```groovy
asyncApi {
    // Path to the AsyncAPI spec (YAML or JSON, AsyncAPI 3.x)
    // Default: src/main/resources/asyncapi.yaml
    inputFile = file('src/main/resources/asyncapi.yaml')

    // Base Java package for all generated types
    // Default: <project.group>.asyncapi
    basePackage = 'com.example.myapp'

    // Generate AsyncApiKafkaConfig @Configuration bean
    // Default: true
    generateKafkaConfig = true

    // Annotate models with @Data @Builder @NoArgsConstructor @AllArgsConstructor
    // Set to false to generate plain getters/setters instead
    // Default: true
    useLombok = true
}
```

### Required `application.yaml`

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: my-group
      auto-offset-reset: earliest
```

---

## Using Generated Classes

### Consumer — add your logic

The consumer class is generated with a `TODO` placeholder:

```java
@Component
public class UsersignedupConsumer {

    @KafkaListener(topics = KafkaTopics.USER_SIGNED_UP,
                   groupId = "${spring.kafka.consumer.group-id}")
    public void onUserSignedUp(@Payload Usersignedup message) {
        // Your business logic here
        log.info("New user: {}", message.getEmail());
    }
}
```

You can either edit the generated file directly, or extend/delegate from it.

### Producer — inject and call

```java
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UsersignedupProducer producer;

    public void registerUser(String email) {
        Usersignedup event = Usersignedup.builder()
            .userId(UUID.randomUUID())
            .email(email)
            .createdAt(OffsetDateTime.now())
            .build();

        producer.send(event);
        // or with a partition key:
        producer.send(email, event);
    }
}
```

### Topic constants

```java
// Use wherever you need the topic name
kafkaTemplate.send(KafkaTopics.USER_SIGNED_UP, payload);
```

---

## Supported AsyncAPI Schema Types

| AsyncAPI type | format | Java type |
|---|---|---|
| `string` | — | `String` |
| `string` | `date-time` | `java.time.OffsetDateTime` |
| `string` | `date` | `java.time.LocalDate` |
| `string` | `uuid` | `java.util.UUID` |
| `string` | `byte` | `byte[]` |
| `integer` | — | `Integer` |
| `integer` | `long` | `Long` |
| `number` | — | `java.math.BigDecimal` |
| `number` | `float` | `Float` |
| `boolean` | — | `Boolean` |
| `array` | — | `java.util.List<T>` |
| object `$ref` | — | resolved class name |

---

## Running the Demo

A fully wired Spring Boot demo project is in the [`demo/`](demo/) directory:

```bash
cd demo
./gradlew build
```

It uses `includeBuild('../asyncapi-generator-plugin')` so you can hack on the plugin and test changes immediately without publishing.

---

## Requirements

- Java 17+
- Gradle 7.6+
- AsyncAPI specification version `3.0.0`

---

## License

Apache 2.0 — see [LICENSE](LICENSE).
