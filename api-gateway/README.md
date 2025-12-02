# API Gateway

Central API Gateway for BookHiHi Microservices Platform.

## Features

### 1. Service Discovery (Eureka)
- Automatic service registration and discovery
- Load balancing via Spring Cloud LoadBalancer
- Dynamic routing with `lb://` prefix

### 2. Authentication & Authorization
- JWT token validation via Identity Service
- Permission-based access control
- Public endpoints configuration

### 3. Response Caching (Redis)
- Configurable TTL per endpoint
- Cache hit/miss headers (`X-Cache`)
- Automatic cache for GET requests

### 4. Rate Limiting
- Redis-based rate limiter
- Configurable tokens per second
- Burst capacity support

### 5. Circuit Breaker (Resilience4j)
- Fault tolerance for downstream services
- Automatic fallback responses
- Health monitoring

### 6. Request/Response Transformation
- `X-Request-ID` - Unique request identifier
- `X-Correlation-ID` - Distributed tracing correlation
- `X-Response-Time` - Response timing
- `X-Gateway-Version` - Gateway version

### 7. Distributed Tracing (Zipkin)
- Request tracing across services
- Sampling configuration
- Trace ID propagation

## Configuration

### Application Properties

```yaml
server:
  port: 8888

eureka:
  client:
    serviceUrl:
      defaultZone: http://eureka:eureka123@localhost:8761/eureka/

cache:
  enabled: true
  ttl:
    books: 300      # 5 minutes
    chapters: 600   # 10 minutes
    default: 60     # 1 minute
```

## Running Locally

### Prerequisites
- Java 21
- Maven
- Docker (for Redis, Eureka)

### Steps

1. Start infrastructure:
```bash
docker-compose up -d redis
```

2. Start Discovery Server:
```bash
cd discovery-server
mvn spring-boot:run
```

3. Start API Gateway:
```bash
cd api-gateway
mvn spring-boot:run
```

## API Endpoints

| Service | Gateway Path | Internal URI |
|---------|-------------|--------------|
| Identity | `/api/v1/identity/**` | `lb://identity-service` |
| Profile | `/api/v1/profile/**` | `lb://profile-service` |
| Book | `/api/v1/book/**` | `lb://book-service` |
| Chapter | `/api/v1/chapter/**` | `lb://chapter-service` |
| Comment | `/api/v1/comment/**` | `lb://comment-service` |
| Chat | `/api/v1/chat/**` | `lb://chat-service` |
| Notification | `/api/v1/notification/**` | `lb://notification-service` |
| File | `/api/v1/file/**` | `lb://file-service` |
| Search | `/api/v1/search/**` | `lb://search-service` |

## Monitoring

- **Health Check**: `GET /actuator/health`
- **Gateway Routes**: `GET /actuator/gateway/routes`
- **Metrics**: `GET /actuator/metrics`
- **Prometheus**: `GET /actuator/prometheus`

## Docker

Build and run with Docker:

```bash
mvn clean package -DskipTests
docker build -t bookhihi/api-gateway .
docker run -p 8888:8888 -e SPRING_PROFILES_ACTIVE=docker bookhihi/api-gateway
```
