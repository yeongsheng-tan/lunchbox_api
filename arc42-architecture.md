# LunchboxAPI - Arc42 Architecture Documentation

## 1. Introduction and Goals

### 1.1 Requirements Overview
LunchboxAPI is a REST API service for managing food items with the following key requirements:
- CRUD operations for food entities
- Per-user accounts with verified email addresses (HTTP Basic Authentication is deprecated, see ADR-003)
- Multi-database support (PostgreSQL/CockroachDB)
- Cloud deployment capability
- Development environment consistency

### 1.2 Quality Goals
| Priority | Quality Goal | Scenario |
|----------|-------------|----------|
| 1 | **Reliability** | API must handle database failures gracefully |
| 2 | **Portability** | Support both PostgreSQL and CockroachDB |
| 3 | **Maintainability** | Clear separation of concerns using Phoenix contexts |
| 4 | **Security** | Users only reach their own foods, with a bearer token |
| 5 | **Testability** | Comprehensive test coverage with isolated test environment |

### 1.3 Stakeholders
| Role | Contact | Expectations |
|------|---------|-------------|
| Developer | Development Team | Clean, maintainable code with good test coverage |
| DevOps | Operations Team | Easy deployment and monitoring |
| API Consumer | Client Applications | Reliable, well-documented REST API |

## 2. Architecture Constraints

### 2.1 Technical Constraints
- **Platform**: Elixir/OTP ecosystem
- **Framework**: Phoenix Framework 1.8+
- **Database**: PostgreSQL (dev/test), CockroachDB (production option)
- **Authentication**: Per-user bearer tokens (~~HTTP Basic Auth only~~, deprecated)
- **Deployment**: Gigalixir cloud platform

### 2.2 Organizational Constraints
- **Development Environment**: Devbox for consistency
- **Testing**: All features must have test coverage
- **Configuration**: Environment variable driven

## 3. System Scope and Context

### 3.1 Business Context

```mermaid
graph TB
    Client[API Client] -->|HTTP/JSON| API[LunchboxAPI]
    API -->|SQL| DB[(Database)]
    API -->|Auth| Auth[Bearer tokens]
    
    subgraph "External Systems"
        Client
    end
    
    subgraph "LunchboxAPI System"
        API
        Auth
        DB
    end
```

### 3.2 Technical Context

```mermaid
graph TB
    subgraph "Client Layer"
        Browser[Web Browser]
        Mobile[Mobile App]
        CLI[CLI Tools]
    end
    
    subgraph "API Layer"
        Phoenix[Phoenix Framework]
        Router[Router]
        Controllers[Controllers]
    end
    
    subgraph "Business Layer"
        Contexts[Phoenix Contexts]
        Schemas[Ecto Schemas]
    end
    
    subgraph "Data Layer"
        Ecto[Ecto ORM]
        PG[(PostgreSQL)]
        CDB[(CockroachDB)]
    end
    
    Browser --> Phoenix
    Mobile --> Phoenix
    CLI --> Phoenix
    
    Phoenix --> Router
    Router --> Controllers
    Controllers --> Contexts
    Contexts --> Schemas
    Schemas --> Ecto
    Ecto --> PG
    Ecto --> CDB
```

## 4. Solution Strategy

### 4.1 Technology Decisions
| Decision | Rationale |
|----------|-----------|
| **Phoenix Framework** | Mature Elixir web framework with excellent performance |
| **Ecto ORM** | Database abstraction supporting multiple adapters |
| **Bearer tokens** | Per user, revocable, safe from quantum computers (ADR-004) |
| ~~**Basic Auth**~~ (deprecated) | Simple, stateless authentication suitable for API |
| **JSON API** | Standard, widely supported data format |
| **Devbox** | Reproducible development environments |

### 4.2 Top-level Decomposition
- **Web Layer**: HTTP handling, routing, authentication
- **Business Layer**: Domain logic, validation, business rules
- **Data Layer**: Database operations, schema definitions

## 5. Building Block View

### 5.1 Level 1: System Overview

```mermaid
graph TB
    subgraph "LunchboxAPI System"
        Web[Web Layer<br/>Phoenix Router & Controllers]
        Business[Business Layer<br/>Contexts & Schemas]
        Data[Data Layer<br/>Ecto Repository]
    end
    
    Client[API Clients] --> Web
    Web --> Business
    Business --> Data
    Data --> DB[(Database)]
```

### 5.2 Level 2: Web Layer Detail

```mermaid
graph TB
    subgraph "Web Layer (LunchboxApiWeb)"
        Router[Router<br/>Route definitions & pipelines]
        FoodController[FoodController<br/>CRUD operations]
        TimeController[TimeController<br/>Utility endpoints]
        FallbackController[FallbackController<br/>Error handling]
        Views[Views<br/>JSON serialization]
    end
    
    Router --> FoodController
    Router --> TimeController
    FoodController --> FallbackController
    TimeController --> FallbackController
    FoodController --> Views
    TimeController --> Views
```

### 5.3 Level 2: Business Layer Detail

```mermaid
graph TB
    subgraph "Business Layer (LunchboxApi)"
        LunchboxContext[Lunchbox Context<br/>Business operations]
        FoodSchema[Food Schema<br/>Data validation]
        Repo[Repository<br/>Database interface]
    end
    
    LunchboxContext --> FoodSchema
    LunchboxContext --> Repo
    FoodSchema --> Repo
```

## 6. Runtime View

### 6.1 API Request Flow

```mermaid
sequenceDiagram
    participant Client
    participant Router
    participant Auth as Auth Pipeline
    participant Controller
    participant Context
    participant Repo
    participant DB as Database
    
    Client->>Router: HTTP Request
    Router->>Auth: Bearer Token Check
    Auth-->>Router: Auth Success
    Router->>Controller: Route to Action
    Controller->>Context: Business Operation
    Context->>Repo: Database Query
    Repo->>DB: SQL Query
    DB-->>Repo: Result Set
    Repo-->>Context: Ecto Structs
    Context-->>Controller: Business Result
    Controller-->>Client: JSON Response
```

### 6.2 Food Creation Flow

```mermaid
sequenceDiagram
    participant Client
    participant FoodController
    participant LunchboxContext
    participant FoodSchema
    participant Repo
    participant DB
    
    Client->>FoodController: POST /api/v1/foods
    FoodController->>LunchboxContext: create_food(params)
    LunchboxContext->>FoodSchema: changeset(food, params)
    FoodSchema-->>LunchboxContext: validated changeset
    LunchboxContext->>Repo: insert(changeset)
    Repo->>DB: INSERT INTO foods
    DB-->>Repo: food record
    Repo-->>LunchboxContext: {:ok, food}
    LunchboxContext-->>FoodController: {:ok, food}
    FoodController-->>Client: 201 Created + JSON
```

## 7. Deployment View

### 7.1 Development Environment

```mermaid
graph TB
    subgraph "Developer Machine"
        Devbox[Devbox Environment]
        Phoenix[Phoenix Server :4000]
        PG[(PostgreSQL :5432)]
        Tests[Test Suite]
    end
    
    Devbox --> Phoenix
    Phoenix --> PG
    Devbox --> Tests
    Tests --> PG
```

### 7.2 Production Environment (Gigalixir)

```mermaid
graph TB
    subgraph "Gigalixir Cloud"
        LB[Load Balancer]
        App1[App Instance 1]
        App2[App Instance N]
        DB[(Managed PostgreSQL)]
    end
    
    Internet --> LB
    LB --> App1
    LB --> App2
    App1 --> DB
    App2 --> DB
```

### 7.3 Alternative Production (CockroachDB Cluster)

```mermaid
graph TB
    subgraph "CockroachDB Cluster"
        Node1[(CockroachDB Node 1<br/>:26257)]
        Node2[(CockroachDB Node 2<br/>:26258)]
        Node3[(CockroachDB Node 3<br/>:26259)]
        AdminUI[Admin UI :8080]
    end
    
    subgraph "Application Layer"
        Phoenix[Phoenix Application]
    end
    
    Phoenix --> Node1
    Phoenix --> Node2
    Phoenix --> Node3
    Node1 -.-> Node2
    Node2 -.-> Node3
    Node3 -.-> Node1
    AdminUI --> Node1
```

## 8. Cross-cutting Concepts

### 8.1 Security
- **Authentication**: Bearer token on all API endpoints except sign-up, login and password reset
- **Authorization**: Users only see and change their own foods
- **Transport**: HTTPS only in production; database and mail server certificates are verified
- **Data Validation**: Ecto changeset validation prevents invalid data
- **Environment Variables**: Sensitive configuration externalized

### 8.2 Error Handling
- **Fallback Controller**: Centralized error response formatting
- **Ecto Changesets**: Validation error collection and reporting
- **Pattern Matching**: Explicit error case handling
- **HTTP Status Codes**: Proper REST status code usage

### 8.3 Testing Strategy
- **Unit Tests**: Schema validation and context functions
- **Integration Tests**: Controller endpoints with database
- **Test Isolation**: Ecto sandbox for database test isolation
- **Test Data**: Factory patterns for test data generation

### 8.4 Configuration Management
- **Environment-based**: Different configs for dev/test/prod
- **External Configuration**: Environment variables for secrets
- **Default Values**: Sensible defaults for development

## 9. Architecture Decisions

### 9.1 ADR-001: Phoenix Framework Choice
**Status**: Accepted  
**Context**: Need for high-performance web API framework  
**Decision**: Use Phoenix Framework with Elixir  
**Consequences**: 
- ✅ Excellent performance and concurrency
- ✅ Mature ecosystem and tooling
- ❌ Learning curve for non-Elixir developers

### 9.2 ADR-002: Multi-Database Support
**Status**: Accepted  
**Context**: Different database requirements for dev vs prod  
**Decision**: Support both PostgreSQL and CockroachDB via Ecto  
**Consequences**:
- ✅ Flexibility in deployment environments
- ✅ Easy local development with PostgreSQL
- ❌ Additional complexity in configuration

### 9.3 ADR-003: Basic Authentication
**Status**: ⚠️ Deprecated, superseded by ADR-004. Kept for history; only the dev dashboard and mailbox still use it  
**Context**: Simple API authentication requirement  
**Decision**: Use HTTP Basic Auth  
**Consequences**:
- ✅ Simple implementation and testing
- ✅ Stateless authentication
- ❌ Limited scalability for complex auth scenarios

### 9.4 ADR-004: Per-user Accounts with Opaque Tokens
**Status**: Accepted  
**Context**: The mobile app shipped the shared Basic Auth login, which anyone could extract, and all users shared one food list  
**Decision**: Accounts with emailed verification and reset codes; random 256-bit bearer tokens stored as SHA-256; Argon2id passwords  
**Consequences**:
- ✅ Tokens can be revoked and don't rely on RSA/ECC signatures, unlike common JWTs
- ✅ Forgotten passwords can be reset
- ❌ Every request reads the token from the database
- ❌ Needs an SMTP provider

## 10. Quality Requirements

### 10.1 Performance
- **Response Time**: < 200ms for CRUD operations
- **Throughput**: Handle 1000+ concurrent requests
- **Database**: Connection pooling for efficient resource usage

### 10.2 Reliability
- **Error Handling**: Graceful degradation on database failures
- **Data Integrity**: Ecto changeset validation prevents corruption
- **Monitoring**: Telemetry integration for observability

### 10.3 Maintainability
- **Code Organization**: Phoenix context pattern for clear boundaries
- **Testing**: Comprehensive test coverage (>90%)
- **Documentation**: Clear API documentation and code comments

## 11. Risks and Technical Debt

### 11.1 Current Risks
| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| Database vendor lock-in | Medium | Low | Multi-database support via Ecto |
| Mail provider outage blocks sign-up and password reset | Medium | Low | Provider can be swapped by configuration |
| ~~Basic Auth limitations~~ (resolved by ADR-004) | Medium | Medium | Plan migration to JWT/OAuth |
| Single point of failure | High | Low | Load balancer and multiple instances |

### 11.2 Technical Debt
- ~~**Authentication**: Basic Auth may not scale for complex scenarios~~ (resolved by ADR-004)
- **Error Handling**: Could benefit from more granular error types
- **Monitoring**: Limited observability in current implementation
- **API Versioning**: No versioning strategy beyond URL prefix

## 12. Glossary

| Term | Definition |
|------|------------|
| **Context** | Phoenix pattern for organizing business logic |
| **Changeset** | Ecto structure for data validation and transformation |
| **Pipeline** | Phoenix router concept for request processing chains |
| **Schema** | Ecto definition of data structure and validation rules |
| **Supervisor** | OTP pattern for fault-tolerant process management |
| **GenServer** | OTP behavior for stateful server processes |
| **Ecto** | Database wrapper and query generator for Elixir |
| **OTP** | Open Telecom Platform - Erlang/Elixir application framework |