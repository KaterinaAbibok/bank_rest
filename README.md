# Bank Card Management REST API

Spring Boot application for managing bank cards with JWT authentication, role-based authorization, and encrypted card storage.

## Features

- **Authentication**: JWT-based authentication with registration and login
- **Authorization**: Role-based access control (ADMIN, USER)
- **Card Management**: Create, block, activate, and delete cards
- **Transfers**: Transfer funds between user's own cards
- **Transfer History**: View all transfers involving user's cards
- **Security**: AES encryption for card numbers, masked display
- **Scheduled Tasks**: Automatic card expiration handling

## Tech Stack

- Java 17
- Spring Boot 4.0.7
- Spring Security with JWT
- Spring Data JPA
- PostgreSQL
- Liquibase
- Docker & Docker Compose
- Swagger/OpenAPI
- Lombok
- MapStruct

## Quick Start with Docker

1. Clone the repository:
```bash
git clone <repository-url>
cd bank_rest-main
```

2. Copy environment file:
```bash
cp .env.example .env
```

3. Start services:
```bash
docker-compose up --build
```

4. Access API documentation: http://localhost:8080/swagger-ui.html

The application will be available on port 8080.

## Manual Setup

### Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 16+

### Database Setup

Create PostgreSQL database:
```bash
createdb bank_db
```

Or use Docker:
```bash
docker run --name bank_postgres -e POSTGRES_DB=bank_db -e POSTGRES_PASSWORD=postgres -p 5432:5432 -d postgres:16
```

### Build and Run

```bash
# Build
mvn clean package

# Run
mvn spring-boot:run
```

Application starts on http://localhost:8080

### Run Tests

```bash
# All tests
mvn test

# With coverage report
mvn test jacoco:report
```

Coverage report will be available at `target/site/jacoco/index.html`

## API Endpoints

### Authentication (Public)

- `POST /api/auth/register` - Register new user (default role: USER)
- `POST /api/auth/login` - Login and receive JWT token

### Admin Endpoints

Require `ROLE_ADMIN`:

- `GET /api/users` - List all users
- `POST /api/users` - Create user with specific role
- `GET /api/users/{id}` - Get user details
- `DELETE /api/users/{id}` - Delete user
- `GET /api/cards` - List all cards (with pagination)
- `POST /api/cards` - Create card for a user
- `POST /api/cards/{id}/block` - Block card
- `PATCH /api/cards/{id}/activate` - Activate card
- `DELETE /api/cards/{id}` - Delete card

### User Endpoints

Require `ROLE_USER`:

- `GET /api/cards/my` - List own cards (with pagination)
- `GET /api/cards/my/{id}` - Get specific own card
- `POST /api/cards/my/{id}/request-block` - Request to block own card
- `POST /api/transfers` - Transfer between own cards
- `GET /api/transfers/my` - View transfer history (with pagination)

## Authentication

All endpoints except `/api/auth/**` require JWT token in Authorization header:

```
Authorization: Bearer <your-jwt-token>
```

### Getting a JWT Token

1. Register a new user:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "password123"
  }'
```

2. Login to get JWT token:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "password123"
  }'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "john",
  "role": "USER"
}
```

3. Use the token in subsequent requests:
```bash
curl -X GET http://localhost:8080/api/cards/my \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

### Default Admin User

- Username: `admin`
- Password: `admin`

## API Examples

### Create a Card (Admin)

```bash
curl -X POST http://localhost:8080/api/cards \
  -H "Authorization: Bearer <admin-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "ownerName": "John Doe",
    "expirationDate": "2027-12-31"
  }'
```

### Transfer Between Cards (User)

```bash
curl -X POST http://localhost:8080/api/transfers \
  -H "Authorization: Bearer <user-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "fromCardId": 1,
    "toCardId": 2,
    "amount": 100.00
  }'
```

### View Transfer History (User)

```bash
curl -X GET "http://localhost:8080/api/transfers/my?page=0&size=10" \
  -H "Authorization: Bearer <user-token>"
```

## Configuration

Key properties in `application.yml`:

- `server.port` - Application port (default: 8080)
- `spring.datasource.url` - Database connection URL
- `jwt.secret` - JWT signing key (externalize for production)
- `jwt.expiration` - Token validity period (24 hours default)
- `app.encryption-key` - AES encryption key (externalize for production)

## Database Migrations

Migrations are in `src/main/resources/db/migration/`:

- `001-create-users.yaml` - Users table with authentication data
- `002-create-cards.yaml` - Cards table with encrypted card numbers
- `003-create-transfers.yaml` - Transfers table for transaction history
- `004-insert-admin.yaml` - Seed admin user

Liquibase runs automatically on startup. Master changelog: `src/main/resources/db.changelog-master.yaml`

## Security Features

- **Card Number Encryption**: Card numbers encrypted with AES before storage
- **Card Number Masking**: Always masked in API responses (`**** **** **** 1234`)
- **Password Hashing**: BCrypt encryption for user passwords
- **Role-Based Access Control**: Separate permissions for USER and ADMIN roles
- **JWT Token Expiration**: Tokens expire after 24 hours
- **Input Validation**: All endpoints validate input data
- **Method Security**: Double-layer security (URL-based + method-based)

## Scheduled Tasks

- **Card Expiration Check**: Runs daily at 1:00 AM
  - Marks cards as EXPIRED when expiration date passes
  - Only affects ACTIVE cards

## Project Structure

```
src/main/java/com/bankcards/
├── controller/     # REST endpoints, request/response handling
├── service/        # Business logic, transactional operations
├── repository/     # Data access layer, JPA repositories
├── entity/         # JPA entities (User, Card, Transfer)
├── dto/            # Request/response objects
├── security/       # JWT filter, UserDetailsService, authentication
├── config/         # Spring configuration (Security, CORS, OpenAPI)
├── exception/      # Custom exceptions and global error handler
├── util/           # Encryption, card number generation/masking
├── scheduler/      # Scheduled tasks (card expiration)
└── mapper/         # MapStruct mappers for entity-DTO conversion
```

## Testing

The project includes comprehensive test coverage:

- **Unit Tests**: Service layer business logic testing
- **Integration Tests**: Controller endpoint testing with MockMvc
- **Security Tests**: Authorization and authentication testing
- **Repository Tests**: Database query testing

Run tests with coverage:
```bash
mvn test jacoco:report
```

View coverage report: `target/site/jacoco/index.html`

Target: 70%+ coverage for critical business logic.

## Development

### Running Locally

```bash
# Start PostgreSQL (if not using Docker)
# Create database: bank_db

# Run application
mvn spring-boot:run
```

### Building JAR

```bash
mvn clean package
java -jar target/bank-rest-1.0.0.jar
```

### Docker Development

```bash
# Build and start all services
docker-compose up --build

# Stop services
docker-compose down

# View logs
docker-compose logs -f app
```

## Environment Variables (Production)

For production deployment, externalize sensitive configuration:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://your-db-host:5432/bank_db
export SPRING_DATASOURCE_USERNAME=your-db-user
export SPRING_DATASOURCE_PASSWORD=your-db-password
export JWT_SECRET=your-secret-key-min-256-bits
export APP_ENCRYPTION_KEY=your-aes-encryption-key
```

## Error Handling

The API returns standardized error responses:

```json
{
  "message": "Validation failed: amount: Amount must be greater than 0"
}
```

Common HTTP status codes:
- `200 OK` - Success
- `201 Created` - Resource created
- `204 No Content` - Success with no body
- `400 Bad Request` - Validation error
- `401 Unauthorized` - Missing or invalid JWT token
- `403 Forbidden` - Insufficient permissions
- `404 Not Found` - Resource not found
- `409 Conflict` - Business logic error (insufficient funds, card not active)

## License

MIT License

## Support

For issues or questions, please create an issue in the repository.
