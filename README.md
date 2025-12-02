# BookHiHi - Story Reading Platform

A modern microservices-based story reading platform built with Spring Boot and React.

## Architecture

This project consists of multiple microservices for a comprehensive story reading experience.

### Backend Services

- **Identity Service** (Port 8080) - User authentication and authorization with JWT
- **Profile Service** (Port 8081) - User profile management and social graph with Neo4j
- **Book Service** (Port 8082) - Book catalog and metadata management with MySQL
- **Chapter Service** (Port 8090) - Chapter content management with MongoDB
- **Comment Service** (Port 8089) - Comments system with MongoDB
- **Post Service** (Port 8083) - Reviews and discussions (Future)
- **File Service** (Port 8084) - File upload and management (Future)
- **Notification Service** (Port 8085) - Real-time notifications with WebSocket and Kafka
- **Search Service** (Port 8086) - Full-text search with Elasticsearch (Future)
- **Chat Service** (Port 8087) - Real-time chat between users (Future)
- **API Gateway** (Port 8888) - Central routing and load balancing with Spring Cloud Gateway

### Frontend

- **Web App** (Port 5173) - Modern React application with Vite

## Tech Stack

### Backend
- Java 21
- Spring Boot 3.2.5
- Spring Security with OAuth2
- Spring Data JPA & MongoDB
- MySQL (Identity, Book services)
- MongoDB (Chapter, Comment, Chat, Notification services)
- Neo4j (Profile service - social graph)
- Elasticsearch (Search service)
- Apache Kafka (Event streaming)
- Redis (Caching and session)
- MapStruct for object mapping
- Lombok for code generation

### Frontend
- React 19
- React Router for navigation
- Axios for HTTP requests
- Vite for build tooling
- Modern CSS with custom design system

## Getting Started

### Prerequisites
- Java 21
- Maven
- Docker & Docker Compose (for infrastructure)
- Node.js 18+ and npm

### Running Infrastructure

```bash
# Start all infrastructure services
docker-compose up -d

# Verify services are running
docker-compose ps

# Initialize Kafka topics
bash init-kafka-topics.sh
```

### Running Services

1. **Start API Gateway**
   ```bash
   cd api-gateway
   mvn spring-boot:run
   ```

2. **Start Identity Service**
   ```bash
   cd identity-service
   mvn spring-boot:run
   ```

3. **Start Book Service**
   ```bash
   cd book-service
   mvn spring-boot:run
   ```

4. **Start Chapter Service**
   ```bash
   cd chapter-service
   mvn spring-boot:run
   ```

5. **Start Comment Service**
   ```bash
   cd comment-service
   mvn spring-boot:run
   ```

6. **Start Profile Service**
   ```bash
   cd profile-service
   mvn spring-boot:run
   ```

7. **Start Web Application**
   ```bash
   cd web-app
   npm install
   npm run dev
   ```

### Database Setup

**MySQL** (via Docker - already configured):
- Database: `book_service` (auto-created)
- Port: 3307
- Credentials: root/root

**MongoDB** (via Docker - already configured):
- Port: 27017
- Credentials: admin/bookhihi_mongo_password
- Databases: Created automatically by services

**Redis** (via Docker - already configured):
- Port: 6380
- Password: bookhihi_redis_password

**Neo4j** (local or Docker):
- Default URI: `bolt://localhost:7687`
- Credentials: neo4j/12345678

## API Endpoints

All services are accessible through the API Gateway at `http://localhost:8888/api/v1`

### Identity Service
- `POST /identity/auth/register` - User registration
- `POST /identity/auth/login` - User login
- `POST /identity/auth/refresh` - Refresh access token
- `GET /identity/users` - Get all users (admin)
- `GET /identity/users/{id}` - Get user by ID

### Book Service
- `GET /book/books` - Get all books (with pagination)
- `GET /book/books/{id}` - Get book by ID
- `POST /book/books` - Create new book (requires auth)
- `PUT /book/books/{id}` - Update book (requires auth)
- `DELETE /book/books/{id}` - Delete book (requires auth)
- `GET /book/books/search?q={query}` - Search books by title/author
- `GET /book/books/category/{category}` - Get books by category
- `GET /book/books/trending` - Get trending books

### Chapter Service
- `GET /chapter/chapters/book/{bookId}` - Get all chapters of a book
- `GET /chapter/chapters/{id}` - Get chapter content by ID
- `POST /chapter/chapters` - Create new chapter (requires auth)
- `PUT /chapter/chapters/{id}` - Update chapter (requires auth)
- `DELETE /chapter/chapters/{id}` - Delete chapter (requires auth)
- `GET /chapter/chapters/{id}/next` - Get next chapter
- `GET /chapter/chapters/{id}/previous` - Get previous chapter

### Comment Service
- `GET /comment/comments/book/{bookId}` - Get comments for a book
- `GET /comment/comments/chapter/{chapterId}` - Get comments for a chapter
- `POST /comment/comments` - Create comment (requires auth)
- `PUT /comment/comments/{id}` - Update comment (requires auth)
- `DELETE /comment/comments/{id}` - Delete comment (requires auth)
- `POST /comment/comments/{id}/like` - Like a comment

### Profile Service
- `GET /profile/users` - Get all user profiles
- `GET /profile/users/{userId}` - Get user profile by ID
- `POST /profile/users` - Create user profile
- `PUT /profile/users/{userId}` - Update profile
- `POST /profile/users/{userId}/follow/{targetId}` - Follow user/author
- `GET /profile/users/{userId}/followers` - Get followers
- `GET /profile/users/{userId}/favorites` - Get favorite books

## Features

✅ User authentication with JWT tokens  
✅ Book catalog with categories and tags  
✅ Chapter-by-chapter reading experience  
✅ Comments system for books and chapters  
✅ User profiles with social features  
✅ Modern, responsive UI with dark theme  
✅ Premium design with glassmorphism effects  
✅ Microservices architecture  
✅ API Gateway routing with rate limiting  
✅ Secure communication between services  
✅ Event-driven architecture with Kafka  
✅ Real-time notifications (Future)  
✅ Full-text search (Future)  
✅ Reading progress tracking (Future)  

## Infrastructure Services

Access management UIs:
- **Kafka UI**: http://localhost:8095
- **Mongo Express**: http://localhost:8088 (admin/admin)
- **Elasticsearch**: http://localhost:9200

## Development

- **Backend**: Each service uses Maven for dependency management
- **Frontend**: Vite for fast development with HMR
- **Code Quality**: Spotless for Java formatting
- **Database Migrations**: Handled automatically by Spring Boot

## Project Structure

```
bookhihi/
├── api-gateway/           # API Gateway service
├── identity-service/      # Authentication service
├── profile-service/       # User profiles service
├── book-service/          # Book metadata service
├── chapter-service/       # Chapter content service
├── comment-service/       # Comments service
├── chat-service/          # Chat service (Future)
├── notification-service/  # Notifications service (Future)
├── search-service/        # Search service (Future)
├── file-service/          # File management service (Future)
├── post-service/          # Posts/Reviews service (Future)
├── web-app/               # React frontend
├── docker-compose.yml     # Infrastructure setup
├── init-kafka-topics.sh   # Kafka initialization
└── README.md              # This file
```

## License

This project is for educational purposes.
