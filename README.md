# 1. Clone repo
git clone <your-public-repo-url>
cd live

# 2. Run application
./mvnw spring-boot:run          # Linux / macOS
mvnw.cmd spring-boot:run        # Windows

# 3. Verify locally
# Health:       http://localhost:8080/health
# Swagger UI:   http://localhost:8080/docs
# OpenAPI JSON: http://localhost:8080/v3/api-docs

# 4. Run unit & concurrency tests
./mvnw test

# 5. Run load simulator (in a second terminal)
java simulator/Simulator.java http://localhost:8080
