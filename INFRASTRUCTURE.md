# BookHiHi Infrastructure - Quick Start Guide

## Prerequisites

- Docker and Docker Compose installed
- Ports available: 2181 (Zookeeper), 9092 (Kafka), 6380 (Redis), 27017 (MongoDB), 9200 (Elasticsearch), 3307 (MySQL)
- Optional Management UIs: 8095 (Kafka UI), 8088 (Mongo Express)

## Quick Start

### 1. Start Infrastructure

```bash
# Navigate to project root
cd c:\Users\Admin\Downloads\bookhihi\bookhihi

# Start all services
docker-compose up -d

# Check status
docker-compose ps
```

### 2. Initialize Kafka Topics

```bash
# On Windows (PowerShell), run:
bash init-kafka-topics.sh

# Or manually create topics:

docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic book.created --partitions 3 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic book.updated --partitions 3 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic chapter.created --partitions 3 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic notification.book --partitions 3 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic notification.chat --partitions 3 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic chat.messages --partitions 5 --replication-factor 1
docker exec -it bookhihi-kafka kafka-topics --create --bootstrap-server localhost:9092 --topic comment.created --partitions 3 --replication-factor 1

# Verify topics created
docker exec -it bookhihi-kafka kafka-topics --list --bootstrap-server localhost:9092
```

### 3. Verify Services

**Kafka UI**: http://localhost:8095  
**Mongo Express**: http://localhost:8088 (admin/admin)  
**Elasticsearch**: http://localhost:9200

**Test Redis**:
```bash
docker exec -it bookhihi-redis redis-cli -a bookhihi_redis_password ping
# Should return: PONG
```

**Test MongoDB**:
```bash
docker exec -it bookhihi-mongodb mongosh -u admin -p bookhihi_mongo_password
# In mongo shell:
show dbs
exit
```

**Test MySQL**:
```bash
docker exec -it bookhihi-mysql mysql -uroot -proot -e "SHOW DATABASES;"
# Should show book_service database
```

## Environment Configuration

Copy `.env.example` to `.env` and customize if needed:

```bash
cp .env.example .env
```

## Service Ports Reference

| Service | Port | Access |
|---------|------|--------|
| Zookeeper | 2181 | Internal |
| Kafka | 9092 | localhost:9092 |
| Kafka UI | 8095 | http://localhost:8095 |
| Redis | 6380 | localhost:6380 |
| MongoDB | 27017 | localhost:27017 |
| Mongo Express | 8088 | http://localhost:8088 |
| Elasticsearch | 9200 | http://localhost:9200 |
| MySQL | 3307 | localhost:3307 |
| API Gateway | 8888 | http://localhost:8888 |

## Microservices Ports

| Service | Port | Database |
|---------|------|----------|
| Identity Service | 8080 | MySQL |
| Profile Service | 8081 | Neo4j |
| Book Service | 8082 | MySQL |
| Post Service | 8083 | PostgreSQL (future) |
| File Service | 8084 | MySQL + S3/MinIO |
| Notification Service | 8085 | MongoDB |
| Search Service | 8086 | Elasticsearch |
| Chat Service | 8087 | MongoDB |
| Comment Service | 8089 | MongoDB |
| Chapter Service | 8090 | MongoDB |
| Recommendation Service | 8091 | Redis (future) |
| Reading Progress Service | 8092 | Redis + MySQL (future) |

## Stopping Services

```bash
# Stop all services
docker-compose down

# Stop and remove volumes (CAUTION: deletes all data)
docker-compose down -v
```

## Troubleshooting

### Kafka not starting
```bash
# Check Zookeeper is running first
docker-compose logs zookeeper

# Restart Kafka
docker-compose restart kafka
```

### Redis connection refused
```bash
# Check Redis logs
docker-compose logs redis

# Test connection
docker exec -it bookhihi-redis redis-cli -a bookhihi_redis_password ping
```

### MongoDB authentication failed
```bash
# Recreate MongoDB with fresh data
docker-compose stop mongodb
docker volume rm bookhihi_mongodb-data
docker-compose up -d mongodb
```

### MySQL connection issues
```bash
# Check MySQL logs
docker-compose logs mysql

# Connect to MySQL
docker exec -it bookhihi-mysql mysql -uroot -proot
```

## Clean Restart

```bash
# Stop everything
docker-compose down

# Remove all volumes
docker volume prune

# Start fresh
docker-compose up -d
```

## Next Steps

1. ✅ Infrastructure running
2. Start API Gateway: `cd api-gateway && mvn spring-boot:run`
3. Start microservices (identity, profile, book, chapter, etc.)
4. Start web-app: `cd web-app && npm run dev`

## Monitoring

- **Kafka Topics & Messages**: http://localhost:8095
- **MongoDB Data**: http://localhost:8088
- **Elasticsearch Indices**: http://localhost:9200/_cat/indices
- **API Gateway Health**: http://localhost:8888/actuator/health
- **API Gateway Metrics**: http://localhost:8888/actuator/metrics
