## Complete Technical Guide

This comprehensive guide explains every component of the project, from configuration files to Java classes, and how they work together to implement RBAC and ABAC authorization using Drools.

---

## Project Architecture Overview

This application follows a layered architecture:

```
┌─────────────────────────────────────────┐
│         HTTP Request (Postman)          │
└───────────────┬─────────────────────────┘
                │
                ▼
┌─────────────────────────────────────────┐
│      AuthzController (REST API)         │  ← Entry point
└───────────────┬─────────────────────────┘
                │
                ▼
┌─────────────────────────────────────────┐
│      AuthzService (Business Logic)      │  ← Orchestrates flow
└───────┬───────────────────┬─────────────┘
        │                   │
        ▼                   ▼
┌──────────────┐   ┌─────────────────────┐
│ Repositories │   │  Drools Rule Engine │
│ (Database)   │   │  (Business Rules)   │
└──────────────┘   └─────────────────────┘
```

**Flow**: Controller → Service → (Database + Drools) → Decision → Response

---

## Step 1: Build Configuration (`build.gradle`)

The `build.gradle` file defines project dependencies and build settings.

### Key Sections Explained:

```gradle
plugins {
    id 'java'
    id 'org.springframework.boot' version '4.0.1'
    id 'io.spring.dependency-management' version '1.1.7'
}
```

**Explanation**:
- `java`: Enables Java compilation
- `org.springframework.boot`: Spring Boot plugin for building executable JARs
- `io.spring.dependency-management`: Manages Spring dependency versions automatically

```gradle
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}
```

**Explanation**: Sets Java 25 as the required version. The toolchain ensures Gradle uses the correct JDK.

```gradle
ext {
    droolsVersion = '8.44.0.Final'
}
```

**Explanation**: Defines a variable for Drools version, making it easy to update all Drools dependencies at once.

### Dependencies Breakdown:

**Drools Dependencies**:
```gradle
implementation "org.drools:drools-core:${droolsVersion}"
implementation "org.drools:drools-compiler:${droolsVersion}"
implementation "org.drools:drools-mvel:${droolsVersion}"
implementation 'org.drools:drools-xml-support:10.0.0'
```

**Explanation**:
- `drools-core`: Core Drools engine for rule execution
- `drools-compiler`: Compiles DRL files into executable rules
- `drools-mvel`: MVEL expression language support (though we use Java dialect)
- `drools-xml-support`: Required to parse `kmodule.xml` configuration

**Spring WebFlux**:
```gradle
implementation 'org.springframework.boot:spring-boot-starter-webflux'
```

**Explanation**: Provides reactive web framework for non-blocking HTTP handling. Returns `Mono<Decision>` instead of blocking `Decision`.

**R2DBC (Reactive Database)**:
```gradle
implementation 'org.springframework.boot:spring-boot-starter-data-r2dbc'
runtimeOnly 'org.mariadb:r2dbc-mariadb:1.1.3'
```

**Explanation**: 
- R2DBC provides reactive database access (non-blocking)
- `r2dbc-mariadb`: MariaDB driver for R2DBC
- Returns `Flux`/`Mono` instead of blocking results

**Lombok**:
```gradle
compileOnly 'org.projectlombok:lombok'
annotationProcessor 'org.projectlombok:lombok'
```

**Explanation**: Reduces boilerplate code. `@Value`, `@Builder`, `@RequiredArgsConstructor` are Lombok annotations that generate code at compile time.

---

## Step 2: Docker Configuration (`docker-compose.yml`)

This file defines the MariaDB database container.

```yaml
services:
  mariadb:
    image: mariadb:latest
    environment:
      MARIADB_ROOT_PASSWORD: root
      MARIADB_DATABASE: authz
      MARIADB_USER: app
      MARIADB_PASSWORD: app
    ports:
      - "3306:3306"
    volumes:
      - mariadb_data:/var/lib/mysql
```

**Explanation**:
- **image**: Uses latest MariaDB Docker image
- **MARIADB_DATABASE**: Automatically creates database named `authz`
- **MARIADB_USER/PASSWORD**: Creates user `app` with password `app` (matches `application.yml`)
- **ports**: Maps container port 3306 to host port 3306
- **volumes**: Persists data in Docker volume `mariadb_data` (survives container restarts)

**Why Docker?**: Isolates the database, easy to start/stop, no local installation needed.

---

## Step 3: Application Configuration (`application.yml`)

Spring Boot configuration file that defines application settings.

```yaml
spring:
  application:
    name: drools_v6_webflux
  r2dbc:
    url: r2dbc:mariadb://localhost:3306/authz
    username: app
    password: app
server:
  port: 8081
logging:
  level:
    org.drools: info
```

**Explanation**:
- **application.name**: Application identifier
- **r2dbc.url**: R2DBC connection string (reactive, non-blocking)
  - Format: `r2dbc:mariadb://host:port/database`
  - Points to Docker container on localhost:3306
- **r2dbc.username/password**: Database credentials (must match Docker Compose)
- **server.port**: HTTP server listens on port 8081
- **logging.level.org.drools**: Sets Drools logging to INFO level

**Why R2DBC?**: WebFlux is reactive (non-blocking), so database access must also be reactive. R2DBC provides this.

---

## Step 4: Drools Configuration (`kmodule.xml`)

Defines how Drools loads and organizes rules.

```xml
<kmodule xmlns="http://www.drools.org/xsd/kmodule">
    <kbase name="authzKBase" packages="rules">
        <ksession name="authzSession" type="stateless"/>
    </kbase>
</kmodule>
```

**Explanation**:
- **kbase**: Knowledge Base - container for rules
  - `name="authzKBase"`: Identifier for this knowledge base
  - `packages="rules"`: Loads all DRL files from `src/main/resources/rules/` package
- **ksession**: Knowledge Session - runtime for executing rules
  - `name="authzSession"`: Must match the name used in `DroolsConfig.java`
  - `type="stateless"`: Stateless session (no state between executions, perfect for authorization)

**Why Stateless?**: Each authorization request is independent. Stateless sessions are faster and don't require cleanup.

**File Location**: Must be in `src/main/resources/META-INF/kmodule.xml` for Drools to find it automatically.

---

## Step 5: Database Schema (`db/schema.sql`)

Defines the database table structure.

```sql
CREATE TABLE IF NOT EXISTS user_roles (
    user_id     VARCHAR(64) NOT NULL,
    role_name   VARCHAR(64) NOT NULL,
    PRIMARY KEY (user_id, role_name)
);

CREATE TABLE IF NOT EXISTS user_attrs (
    user_id     VARCHAR(64) NOT NULL,
    attr_key    VARCHAR(80) NOT NULL,
    attr_value  VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, attr_key)
);
```

**Explanation**:
- **user_roles**: Stores RBAC data
  - Composite primary key: `(user_id, role_name)` - one user can have multiple roles
  - Example: `('u-admin', 'ADMIN')`, `('u-it', 'IT_USER')`
- **user_attrs**: Stores ABAC data
  - Composite primary key: `(user_id, attr_key)` - one user can have multiple attributes
  - Example: `('u-admin', 'department', 'SECURITY')`, `('u-admin', 'clearance', 'HIGH')`

**Why separate tables?**: 
- RBAC (roles) and ABAC (attributes) are different concerns
- Flexible: easy to add new roles/attributes without schema changes
- Normalized: avoids data duplication

---

## Step 6: Sample Data (`db/data.sql`)

Provides test data for development and testing.

```sql
INSERT INTO user_roles(user_id, role_name) VALUES
    ('u-admin', 'ADMIN'),
    ('u-it', 'IT_USER'),
    ('u-guest', 'GUEST');

INSERT INTO user_attrs(user_id, attr_key, attr_value) VALUES
    ('u-admin', 'department', 'SECURITY'),
    ('u-admin', 'clearance', 'HIGH'),
    ('u-it', 'department', 'IT'),
    ('u-it', 'clearance', 'MEDIUM'),
    ('u-guest', 'department', 'PUBLIC'),
    ('u-guest', 'clearance', 'LOW');
```

**Explanation**:
- **u-admin**: Has ADMIN role, SECURITY department, HIGH clearance
- **u-it**: Has IT_USER role, IT department, MEDIUM clearance
- **u-guest**: Has GUEST role, PUBLIC department, LOW clearance

**Purpose**: Allows testing all authorization scenarios without creating real users.

---

## Step 7: Domain Models

Domain classes represent data structures used throughout the application.

### 7.1: `AccessRequest.java`

Represents an authorization request with all necessary context.

```java
@Value
@Builder
public class AccessRequest {
    String userId;
    String httpMethod;
    String path;
    Set<String> roles;           // RBAC input
    Map<String, String> attrs;   // ABAC input
    
    public String getDepartment() {
        return attrs != null ? attrs.get("department") : null;
    }
    
    public String getClearance() {
        return attrs != null ? attrs.get("clearance") : null;
    }
}
```

**Explanation**:
- **@Value**: Lombok annotation - makes class immutable (final fields, no setters)
- **@Builder**: Lombok annotation - generates builder pattern for easy object creation
- **Fields**:
  - `userId`: Who is making the request
  - `httpMethod`: What action (GET, POST, etc.)
  - `path`: What resource (`/admin/users`, `/vault/rotate`)
  - `roles`: Set of role names (e.g., `["ADMIN"]`) - used for RBAC
  - `attrs`: Map of attributes (e.g., `{department: "SECURITY", clearance: "HIGH"}`) - used for ABAC
- **Helper methods**: `getDepartment()`, `getClearance()` - used in Drools rules for cleaner syntax

**Why immutable?**: Prevents accidental modification after creation, thread-safe.

**Usage**: Created in `AuthzService`, passed to Drools rules for evaluation.

---

### 7.2: `Decision.java`

Represents the authorization decision result.

```java
@Value
public class Decision {
    public enum Effect { PERMIT, DENY }
    Effect effect;
    String reason;

    public static Decision permit(String reason) { 
        return new Decision(Effect.PERMIT, reason); 
    }
    public static Decision deny(String reason) { 
        return new Decision(Effect.DENY, reason); 
    }
}
```

**Explanation**:
- **Effect enum**: Two possible outcomes - PERMIT or DENY
- **reason**: Human-readable explanation (e.g., "RBAC: ADMIN allowed for /admin")
- **Static factory methods**: Convenient way to create decisions

**Why enum?**: Type-safe, prevents invalid values like "ALLOW" or "REJECT".

**Usage**: Returned by `AuthzService`, serialized to JSON in HTTP response.

---

### 7.3: `PolicyContext.java`

Context object that Drools rules modify to set the decision.

```java
@Getter
public class PolicyContext {
    private Decision decision = Decision.deny("No rule matched (default deny)");

    public void permit(String reason) { 
        this.decision = Decision.permit(reason); 
    }
    public void deny(String reason) { 
        this.decision = Decision.deny(reason); 
    }
}
```

**Explanation**:
- **Default decision**: DENY (secure by default - if no rule matches, deny access)
- **permit()/deny()**: Methods called by Drools rules to set the decision
- **Why mutable?**: Drools rules need to modify this object in their `then` clauses

**Usage**: 
1. Created in `AuthzService`
2. Passed to Drools along with `AccessRequest`
3. Rules call `permit()` or `deny()` based on conditions
4. `AuthzService` reads `decision` after rule execution

**Why separate from Decision?**: Allows default deny behavior and provides methods for rules to call.

---

### 7.4: `UserRoleRow.java` and `UserAttrRow.java`

Entity classes for database mapping.

```java
@Value
@Table("user_roles")
public class UserRoleRow {
    @Id
    @Column("user_id")
    String userId;

    @Column("role_name")
    String roleName;
}
```

**Explanation**:
- **@Table**: Maps to `user_roles` table
- **@Id**: Marks primary key (Spring Data R2DBC requirement)
- **@Column**: Maps Java field to database column
- **Note**: Table has composite key `(user_id, role_name)`, but R2DBC requires single `@Id`, so we use `userId` pragmatically

**Why separate Row classes?**: 
- Clean separation between domain models (`AccessRequest`) and database entities
- `AccessRequest` uses `Set<String>` for roles, not `List<UserRoleRow>`

**Usage**: Used by repositories to map database results to Java objects.

---

## Step 8: Repositories

Repositories provide reactive database access using Spring Data R2DBC.

### 8.1: `UserRoleRepository.java`

```java
public interface UserRoleRepository extends Repository<UserRoleRow, String> {
    @Query("select role_name from user_roles where user_id = :userId")
    Flux<String> findRoles(String userId);
}
```

**Explanation**:
- **Extends Repository**: Spring Data R2DBC interface (no implementation needed)
- **@Query**: Custom SQL query
- **Flux<String>**: Reactive stream that emits multiple `String` values (role names)
- **Returns only role_name**: Not the full `UserRoleRow`, just the role strings

**Why Flux?**: One user can have multiple roles, so we get a stream of role names.

**Usage**: Called by `AuthzService` to fetch roles, collected into a `Set<String>`.

---

### 8.2: `UserAttrRepository.java`

```java
public interface UserAttrRepository extends Repository<UserAttrRow, String> {
    @Query("select attr_key, attr_value from user_attrs where user_id = :userId")
    Flux<UserAttrRow> findAttrs(String userId);
}
```

**Explanation**:
- **Returns Flux<UserAttrRow>**: Stream of attribute rows
- **Query selects both key and value**: Needed to build the Map

**Usage**: Called by `AuthzService`, collected into `Map<String, String>` where key=attr_key, value=attr_value.

---

## Step 9: Drools Configuration Class (`DroolsConfig.java`)

Spring configuration that sets up the Drools rule engine.

```java
@Configuration
public class DroolsConfig {

    private static final Logger log = LoggerFactory.getLogger(DroolsConfig.class);

    @Bean
    public KieContainer kieContainer() {
        try {
            log.info("Starting Drools KieContainer initialization...");
            log.info("Using KieClasspathContainer to load rules from classpath...");
            
            KieServices kieServices = KieServices.Factory.get();
            KieContainer kieContainer = kieServices.getKieClasspathContainer();
            
            log.info("KieContainer created successfully!");
            log.info("Available KieBases: {}", kieContainer.getKieBaseNames());
            
            return kieContainer;

        } catch (Exception e) {
            log.error("Failed to create KieContainer", e);
            throw new RuntimeException("Failed to create KieContainer", e);
        }
    }

    @Bean
    public StatelessKieSession authzSession(KieContainer kieContainer) {
        try {
            log.info("Creating StatelessKieSession 'authzSession'...");
            
            StatelessKieSession session = kieContainer.newStatelessKieSession("authzSession");
            
            if (session == null) {
                log.error("Failed to create session 'authzSession'. Please check kmodule.xml configuration.");
                throw new RuntimeException("Failed to create StatelessKieSession 'authzSession'");
            }
            
            log.info("StatelessKieSession 'authzSession' created successfully!");
            return session;
            
        } catch (Exception e) {
            log.error("Failed to create StatelessKieSession", e);
            throw new RuntimeException("Failed to create StatelessKieSession", e);
        }
    }
}
```

**Explanation**:
- **@Configuration**: Spring annotation - this class defines beans
- **@Bean**: Methods annotated with @Bean create Spring-managed objects
- **Logger**: SLF4J logger for tracking Drools initialization progress
- **kieContainer()**: 
  - `KieServices.Factory.get()`: Gets Drools service factory
  - `getKieClasspathContainer()`: Automatically loads rules from classpath based on `kmodule.xml`
  - Returns `KieContainer` - container for compiled rules
  - Logs available KieBases for debugging
  - Includes error handling with descriptive messages
- **authzSession()**: 
  - Creates stateless session named "authzSession" (must match `kmodule.xml`)
  - Includes null check to catch configuration issues early
  - Injected into `AuthzService` for rule execution

**Why separate beans?**: 
- `KieContainer` loads and compiles rules once at startup
- `StatelessKieSession` is created from container, used for execution

**Why logging and error handling?**:
- Logging helps track initialization progress during startup
- Try-catch with descriptive errors makes debugging easier when `kmodule.xml` is misconfigured
- Null check on session catches issues early rather than failing at runtime

**When does this run?**: During Spring Boot startup, before any requests are processed.

---

## Step 10: Service Layer (`AuthzService.java`)

Orchestrates the authorization flow: fetches data, creates request object, executes rules.

```java
@Service
@RequiredArgsConstructor
public class AuthzService {
    private final UserRoleRepository roleRepo;
    private final UserAttrRepository attrRepo;
    private final StatelessKieSession authzSession;

    public Mono<Decision> authorize(String userId, String method, String path) {
        // Step 1: Fetch roles reactively
        Mono<Set<String>> rolesMono = 
            roleRepo.findRoles(userId).collect(Collectors.toSet());

        // Step 2: Fetch attributes reactively
        Mono<Map<String, String>> attrsMono = 
            attrRepo.findAttrs(userId)
                .collectMap(UserAttrRow::getAttrKey, UserAttrRow::getAttrValue);

        // Step 3: Combine both results and create AccessRequest
        return Mono.zip(rolesMono, attrsMono)
            .map(tuple -> AccessRequest.builder()
                .userId(userId)
                .httpMethod(method)
                .path(path)
                .roles(tuple.getT1())      // Set<String> from rolesMono
                .attrs(tuple.getT2())      // Map<String, String> from attrsMono
                .build())
            // Step 4: Execute Drools rules
            .flatMap(req -> Mono.fromCallable(() -> {
                PolicyContext ctx = new PolicyContext();
                authzSession.execute(java.util.List.of(ctx, req));
                return ctx.getDecision();
            })
            .subscribeOn(Schedulers.boundedElastic()));
    }
}
```

**Step-by-Step Explanation**:

1. **Fetch Roles** (`rolesMono`):
   - `roleRepo.findRoles(userId)`: Returns `Flux<String>` (stream of role names)
   - `.collect(Collectors.toSet())`: Collects stream into `Set<String>`
   - Wrapped in `Mono` (reactive single value)

2. **Fetch Attributes** (`attrsMono`):
   - `attrRepo.findAttrs(userId)`: Returns `Flux<UserAttrRow>`
   - `.collectMap(...)`: Collects into `Map<String, String>` (key=attr_key, value=attr_value)

3. **Combine Results** (`Mono.zip`):
   - Waits for both database queries to complete
   - Combines results into a tuple `(Set<String>, Map<String, String>)`

4. **Create AccessRequest**:
   - Uses builder pattern to create immutable `AccessRequest`
   - Includes all context: userId, method, path, roles, attrs

5. **Execute Drools Rules**:
   - `Mono.fromCallable()`: Wraps blocking Drools execution in reactive context
   - `PolicyContext ctx = new PolicyContext()`: Creates context with default DENY
   - `authzSession.execute(List.of(ctx, req))`: 
     - Inserts both objects into Drools working memory
     - Rules evaluate conditions and call `ctx.permit()` or `ctx.deny()`
   - `return ctx.getDecision()`: Returns the decision set by rules

6. **Threading** (`.subscribeOn(Schedulers.boundedElastic())`):
   - Drools rule execution is CPU-bound and blocking
   - WebFlux uses Netty event loop (non-blocking threads)
   - `.subscribeOn(Schedulers.boundedElastic())`: Moves Drools execution to a thread pool
   - Prevents blocking the event loop, maintaining reactive performance

**Why Reactive?**: 
- Database queries are non-blocking (R2DBC)
- Multiple requests can be processed concurrently
- Better resource utilization than blocking threads

**Key Design Decisions**:
- `Mono.zip()`: Fetches roles and attributes in parallel (faster than sequential)
- `Mono.fromCallable()`: Bridges blocking Drools to reactive world
- Default DENY: Secure by default if no rule matches

---

## Step 11: Controller Layer (`AuthzController.java`)

REST API endpoint that receives HTTP requests and delegates to the service.

```java
@RestController
@RequestMapping("/api/v1/authzs")
@RequiredArgsConstructor
public class AuthzController {
    private final AuthzService authzService;

    @GetMapping("/authz/check")
    public Mono<Decision> check(
            @RequestParam String userId,
            @RequestParam String method,
            @RequestParam String path
    ) {
        return authzService.authorize(userId, method, path);
    }

    @PostMapping("/vault/rotate")
    @ResponseStatus(HttpStatus.OK)
    public Mono<String> rotate() {
        return Mono.just("rotated");
    }
}
```

**Explanation**:
- **@RestController**: Spring annotation - marks class as REST controller, auto-serializes responses to JSON
- **@RequestMapping("/api/v1/authzs")**: Base path for all endpoints in this controller
- **@RequiredArgsConstructor**: Lombok - generates constructor for `final` fields (dependency injection)
- **@GetMapping("/authz/check")**: Maps GET requests to `/api/v1/authzs/authz/check`
- **@RequestParam**: Extracts query parameters from URL
  - `userId=u-admin&method=GET&path=/admin/users` → `userId="u-admin"`, `method="GET"`, `path="/admin/users"`
- **Returns Mono<Decision>**: Reactive return type - Spring WebFlux handles serialization to JSON

**Endpoint Details**:
1. **Authorization Check** (`/authz/check`):
   - **Purpose**: Check if a user is authorized for a specific action
   - **Parameters**: userId, method (HTTP method), path (resource path)
   - **Returns**: `Decision` with effect (PERMIT/DENY) and reason

2. **Protected Endpoint** (`/vault/rotate`):
   - **Purpose**: Example of a protected resource
   - **Note**: In production, you'd add authorization filter/interceptor that calls `/authz/check` first

**Request Flow**:
```
HTTP GET /api/v1/authzs/authz/check?userId=u-admin&method=GET&path=/admin/users
    ↓
AuthzController.check()
    ↓
AuthzService.authorize()
    ↓
[Database queries + Drools rules]
    ↓
Decision {effect: PERMIT, reason: "RBAC: ADMIN allowed for /admin"}
    ↓
JSON Response: {"effect":"PERMIT","reason":"RBAC: ADMIN allowed for /admin"}
```

---

## Step 12: Main Application Class (`DroolsV6WebfluxApplication.java`)

Spring Boot entry point that starts the application.

```java
@SpringBootApplication
public class DroolsV6WebfluxApplication {
    public static void main(String[] args) {
        SpringApplication.run(DroolsV6WebfluxApplication.class, args);
    }
}
```

**Explanation**:
- **@SpringBootApplication**: Combines three annotations:
  - `@Configuration`: Marks class as configuration source
  - `@EnableAutoConfiguration`: Enables Spring Boot auto-configuration
  - `@ComponentScan`: Scans for `@Component`, `@Service`, `@Repository`, etc.
- **main()**: Application entry point
- **SpringApplication.run()**: 
  - Starts Spring context
  - Loads all `@Configuration` classes (including `DroolsConfig`)
  - Creates beans (repositories, services, controllers, Drools session)
  - Starts embedded web server (Tomcat/Netty)
  - Application is ready to accept requests

**What Happens at Startup**:
1. Spring Boot scans for components
2. `DroolsConfig` creates `KieContainer` and `StatelessKieSession`
3. Drools loads and compiles rules from `rules/authz.drl`
4. Database connection pool is created (R2DBC)
5. Controllers are registered, routes are mapped
6. Web server starts on port 8081
7. Application ready!

---

## Step 13: Drools Rules (`rules/authz.drl`)

Business rules written in Drools Rule Language (DRL) that define authorization logic.

### Rule Structure

Each rule has three parts:
1. **Rule name**: Identifier for the rule
2. **When clause**: Conditions that must be true (pattern matching)
3. **Then clause**: Actions to execute when conditions match

### Rule 1: RBAC_ADMIN_all_admin_paths

```drl
rule "RBAC_ADMIN_all_admin_paths"
when
    $ctx : PolicyContext()
    $req : AccessRequest(
        path matches "^/admin(/.*)?$",
        roles contains "ADMIN"
    )
then
    $ctx.permit("RBAC: ADMIN allowed for /admin");
end
```

**Explanation**:
- **Rule name**: `"RBAC_ADMIN_all_admin_paths"` - descriptive name for debugging
- **When clause**:
  - `$ctx : PolicyContext()`: Matches any `PolicyContext` object, binds to variable `$ctx`
  - `$req : AccessRequest(...)`: Matches `AccessRequest` with conditions:
    - `path matches "^/admin(/.*)?$"`: Path must start with `/admin` (regex pattern)
      - `^/admin`: Starts with `/admin`
      - `(/.*)?`: Optionally followed by `/` and anything
      - Examples: `/admin`, `/admin/`, `/admin/users`, `/admin/users/123`
    - `roles contains "ADMIN"`: User's roles set must contain "ADMIN"
- **Then clause**: 
  - `$ctx.permit(...)`: Calls `permit()` method on PolicyContext
  - Sets decision to PERMIT with reason message

**Why regex?**: Flexible path matching - `/admin/*` matches any path under `/admin`.

---

### Rule 2: RBAC_IT_read_it_paths

```drl
rule "RBAC_IT_read_it_paths"
when
  $ctx : PolicyContext()
  $req : AccessRequest(
    httpMethod == "GET",
    path matches "^/it(/.*)?$",
    roles contains "IT_USER"
  )
then
  $ctx.permit("RBAC: IT_USER can read /it");
end
```

**Explanation**:
- **Additional condition**: `httpMethod == "GET"` - only allows GET requests
- **Path pattern**: `^/it(/.*)?$` - matches paths starting with `/it`
- **Role check**: `roles contains "IT_USER"` - requires IT_USER role
- **Result**: IT_USER can only READ (`GET`) `/it/*` paths, not write (`POST`)

**Why method check?**: Differentiates read vs write permissions for the same path.

---

### Rule 3: ABAC_security_high_can_rotate_vault

```drl
rule "ABAC_security_high_can_rotate_vault"
when
  $ctx : PolicyContext()
  $req : AccessRequest(
    httpMethod == "POST",
    path == "/vault/rotate",
    getDepartment() == "SECURITY",
    getClearance() == "HIGH"
  )
then
  $ctx.permit("ABAC: SECURITY + HIGH can rotate vault");
end
```

**Explanation**:
- **ABAC (Attribute-Based)**: Uses attributes instead of roles
- **Conditions**:
  - `httpMethod == "POST"`: Must be POST request
  - `path == "/vault/rotate"`: Exact path match (not regex)
  - `getDepartment() == "SECURITY"`: Uses helper method from `AccessRequest`
  - `getClearance() == "HIGH"`: Requires HIGH clearance level
- **Why helper methods?**: `getDepartment()` is cleaner than `attrs.get("department")` in Drools Java dialect

**ABAC vs RBAC**: 
- RBAC: "Who you are" (role-based)
- ABAC: "What attributes you have" (attribute-based, more flexible)

---

### Rule 4: ABAC_guest_denied_vault_rotate

```drl
rule "ABAC_guest_denied_vault_rotate"
salience 10
when
  $ctx : PolicyContext()
  $req : AccessRequest(
    path == "/vault/rotate",
    roles contains "GUEST"
  )
then
  $ctx.deny("ABAC: GUEST denied rotating vault");
end
```

**Explanation**:
- **Salience 10**: Rule priority - higher salience = evaluated first
- **Purpose**: Explicit deny for GUEST users (even if they somehow had SECURITY department)
- **Why salience?**: Ensures deny rules fire before permit rules
- **Default salience**: 0 (lower priority)

**Rule Priority**:
1. Salience 10: `ABAC_guest_denied_vault_rotate` (evaluated first)
2. Salience 0 (default): All other rules

---

### Rule Execution Flow

When `authzSession.execute(List.of(ctx, req))` is called:

1. **Insert facts**: Both `PolicyContext` and `AccessRequest` are inserted into working memory
2. **Pattern matching**: Drools evaluates each rule's `when` clause
3. **Rule activation**: Matching rules are added to agenda
4. **Rule execution**: Rules fire based on salience (higher first)
5. **Decision set**: Rules call `ctx.permit()` or `ctx.deny()`
6. **Result**: `ctx.getDecision()` returns the final decision

**Important**: If multiple rules match, the last one to fire wins (unless salience changes order).

---

## Step 14: Complete Request Flow

Here's the complete flow from HTTP request to response:

```
1. HTTP Request
   GET /api/v1/authzs/authz/check?userId=u-admin&method=GET&path=/admin/users
   ↓
2. AuthzController.check()
   - Extracts: userId="u-admin", method="GET", path="/admin/users"
   - Calls: authzService.authorize("u-admin", "GET", "/admin/users")
   ↓
3. AuthzService.authorize()
   - Creates Mono<Set<String>> rolesMono (fetches from database)
   - Creates Mono<Map<String, String>> attrsMono (fetches from database)
   ↓
4. Database Queries (Parallel)
   - UserRoleRepository.findRoles("u-admin") → Flux<String> → ["ADMIN"]
   - UserAttrRepository.findAttrs("u-admin") → Flux<UserAttrRow> → 
     [{userId: "u-admin", attrKey: "department", attrValue: "SECURITY"},
      {userId: "u-admin", attrKey: "clearance", attrValue: "HIGH"}]
   ↓
5. Mono.zip() combines results
   - Tuple: (Set["ADMIN"], Map{department: "SECURITY", clearance: "HIGH"})
   ↓
6. AccessRequest created
   AccessRequest {
     userId: "u-admin",
     httpMethod: "GET",
     path: "/admin/users",
     roles: ["ADMIN"],
     attrs: {department: "SECURITY", clearance: "HIGH"}
   }
   ↓
7. Drools Rule Execution
   - PolicyContext created (default: DENY)
   - Both objects inserted into Drools working memory
   - Rules evaluated:
     * Rule 1: path matches "/admin", roles contains "ADMIN" → MATCHES
       → ctx.permit("RBAC: ADMIN allowed for /admin")
     * Rule 2: httpMethod == "GET", path matches "/it", roles contains "IT_USER" → NO MATCH
     * Rule 3: path == "/vault/rotate", ... → NO MATCH
     * Rule 4: path == "/vault/rotate", roles contains "GUEST" → NO MATCH
   - Decision: PERMIT (set by Rule 1)
   ↓
8. Decision returned
   Decision {
     effect: PERMIT,
     reason: "RBAC: ADMIN allowed for /admin"
   }
   ↓
9. JSON Response
   {
     "effect": "PERMIT",
     "reason": "RBAC: ADMIN allowed for /admin"
   }
```

---

## Step 15: How to Run the Project

### Prerequisites Setup

1. **Verify Java 25**:
   ```bash
   java -version
   # Should show version 25.x.x
   ```

2. **Verify Docker**:
   ```bash
   docker --version
   docker-compose --version
   ```

### Step-by-Step Execution

#### Step 1: Start Database

```bash
docker-compose up -d
```

**What happens**:
- Downloads MariaDB image (if not cached)
- Creates container with database `authz`
- Creates user `app` with password `app`
- Exposes port 3306
- Creates persistent volume `mariadb_data`

**Verify**:
```bash
docker-compose ps
# Should show mariadb container as "Up"
```

#### Step 2: Initialize Database Schema and Data

**Option A: Manual (if auto-init doesn't work)**:
```bash
# Connect to database
docker-compose exec mariadb mysql -u app -papp authz

# Run schema
SOURCE /path/to/schema.sql;

# Run data
SOURCE /path/to/data.sql;

# Verify
SELECT * FROM user_roles;
SELECT * FROM user_attrs;
EXIT;
```

**Option B: Copy files into container**:
```bash
docker-compose exec -T mariadb mysql -u app -papp authz < src/main/resources/db/schema.sql
docker-compose exec -T mariadb mysql -u app -papp authz < src/main/resources/db/data.sql
```

#### Step 3: Build the Application

```bash
./gradlew clean build
```

**What happens**:
- Downloads dependencies (Spring Boot, Drools, etc.)
- Compiles Java source files
- Compiles Drools DRL rules
- Runs tests (if any)
- Creates JAR file in `build/libs/`

**Expected output**: `BUILD SUCCESSFUL`

#### Step 4: Run the Application

```bash
./gradlew bootRun
```

**What happens**:
1. Spring Boot starts
2. `DroolsConfig` creates `KieContainer`
3. Drools loads `kmodule.xml` and compiles `rules/authz.drl`
4. `DroolsConfig` creates `StatelessKieSession`
5. Database connection pool created
6. Controllers registered
7. Web server starts on port 8081

**Expected logs**:
```
Starting Drools KieContainer initialization...
KieContainer created successfully!
StatelessKieSession 'authzSession' created successfully!
Tomcat started on port 8081
Started DroolsV6WebfluxApplication in X seconds
```

#### Step 5: Test the Application

**Using curl**:
```bash
curl "http://localhost:8081/api/v1/authzs/authz/check?userId=u-admin&method=GET&path=/admin/users"
```

**Expected response**:
```json
{"effect":"PERMIT","reason":"RBAC: ADMIN allowed for /admin"}
```

**Using Postman**: See "Postman Testing Examples" section below.

---

## Step 16: Understanding Key Concepts

### Reactive Programming (WebFlux)

**Traditional (Blocking)**:
```java
List<String> roles = repository.findRoles(userId);  // Blocks thread
Decision decision = service.authorize(...);          // Blocks thread
return decision;                                     // Blocks until complete
```

**Reactive (Non-Blocking)**:
```java
Mono<Set<String>> roles = repository.findRoles(userId)  // Returns immediately
    .collect(Collectors.toSet());                        // Non-blocking
Mono<Decision> decision = service.authorize(...);         // Returns immediately
return decision;                                          // Completes asynchronously
```

**Benefits**:
- Thread efficiency: One thread can handle many requests
- Better scalability: Handles more concurrent requests
- Non-blocking I/O: Database queries don't block threads

### Stateless vs Stateful Sessions

**StatelessKieSession** (used in this project):
- No state between executions
- Each `execute()` call is independent
- Faster, simpler, perfect for authorization
- No cleanup needed

**StatefulKieSession** (not used):
- Maintains state between executions
- Facts persist across multiple `fireAllRules()` calls
- More complex, requires cleanup
- Used for long-running processes

### Rule Evaluation Order

1. **Salience**: Higher salience rules fire first
2. **Agenda Group**: Rules in same group fire together
3. **Activation Group**: Only one rule in group fires
4. **Default**: FIFO (first in, first out)

In this project: Only salience is used (Rule 4 has salience 10).

---

## Summary

This project demonstrates:

1. **Reactive Architecture**: WebFlux + R2DBC for non-blocking I/O
2. **Rule-Based Authorization**: Drools for flexible business rules
3. **RBAC + ABAC**: Both role-based and attribute-based access control
4. **Clean Architecture**: Separation of concerns (Controller → Service → Repository)
5. **Immutable Domain Models**: Thread-safe, predictable behavior
6. **Default Deny**: Secure by default if no rule matches

**Key Files**:
- `build.gradle`: Dependencies
- `docker-compose.yml`: Database setup
- `application.yml`: Spring configuration
- `kmodule.xml`: Drools configuration
- `authz.drl`: Business rules
- `DroolsConfig.java`: Drools bean setup
- `AuthzService.java`: Business logic
- `AuthzController.java`: REST API

**Next Steps**:
- Add more rules to `authz.drl`
- Add new user roles/attributes to database
- Integrate authorization into actual protected endpoints
- Add logging/monitoring
- Add unit tests for rules