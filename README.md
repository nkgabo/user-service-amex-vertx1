# User Service - for AMEX
User Management Service built with Java and Vertx.
Includes patterns, thread safety, extensibility and testability.

## User Management with in-memory and thread-safe service
- Task 1: Custom `UserNotFoundException` exception
- Task 2: Thread-safe in-memory user service with concurrent access support
- Task 3: Unit tests for all service methods
- Task 4: Dependency injection for data store abstraction
- Task 5: REST API with error handling
- Task 6: Docker containerization

## Running with Docker
- docker build -t amex-app .
- docker run -d -p 8080:8080 amex-app

## Setup Environment for Development
- Java
- Maven
- Docker
- IntelliJ


## API Endpoints
### Create User
POST /users  
Body: {"name":"Gabriel Tinoco","email":"gabriel.Tinoco@amex.com"}

### Get User by ID
GET /users/:id

### Get All Users
GET /users

### Update User Email
PUT /users/:id/email  
Body: {"email":"Gabriel_Tinoco@amex.com"}

### Delete User
DELETE /users/:id


# CURL
# Create users
curl -X POST http://localhost:8080/users -H "Content-Type: application/json" -d "{\"name\":\"Gabriel Tinoco\",\"email\":\"gtinoco@amex.com\"}"
curl -X POST http://localhost:8080/users -H "Content-Type: application/json" -d "{\"name\":\"Gabriel Smith\",\"email\":\"gsmith@amex.com\"}"

# List users
curl http://localhost:8080/users

# Get user
curl http://localhost:8080/users/1

# Update email
curl -X PUT http://localhost:8080/users/1/email -H "Content-Type: application/json" -d "{\"email\":\"gabriel.tinoco@amex.com\"}"

# Verify update
curl http://localhost:8080/users/1

# Delete user
curl -X DELETE http://localhost:8080/users/1

# Verify deletion (404 expected)
curl http://localhost:8080/users/1


## Testing
### Run All Tests
```bash
  mvn test
```

### Run Specific Test Class
```bash
mvn test -Dtest=InMemoryUserRepositoryTest
mvn test -Dtest=UserServiceTest
```