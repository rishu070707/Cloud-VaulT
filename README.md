# CloudVault

## Overview
CloudVault is a production-style distributed file storage backend inspired by Google Drive and Dropbox. It separates metadata, object data, and cache concerns so files can be stored efficiently while metadata remains queryable and auditable.

## Features
- User registration, login, JWT authentication
- Folder hierarchy with ownership validation
- File metadata and download APIs
- File versioning and restore workflows
- File sharing with permission checks
- Resumable multipart uploads with chunk tracking
- Redis-backed metadata caching
- PostgreSQL for relational metadata
- MinIO / S3-compatible object storage for binary data
- Swagger / OpenAPI and actuator endpoints
- Docker Compose for local orchestration

## Architecture

Client
  |
  v
Spring Boot API
  |
  +---- PostgreSQL (metadata, auth, folders, files, shares, upload state)
  |
  +---- Redis (metadata cache)
  |
  +---- S3 / MinIO (object bytes)

## Tech Stack
- Java 21
- Spring Boot 3.x
- Spring Security
- Spring Data JPA
- PostgreSQL
- Redis
- MinIO / S3-compatible storage
- JWT
- Flyway
- Maven
- Docker Compose
- Swagger UI
- JUnit 5, Mockito, Testcontainers

## Database Schema
PostgreSQL stores:
- users
- folders
- files
- file_versions
- file_shares
- multipart_uploads
- upload_parts

S3/MinIO stores:
- actual file object bytes
- multipart upload object parts

Redis stores:
- frequently accessed metadata and cache entries

This separation is intentional: relational storage is optimized for transactional metadata and authorization, while object storage is optimized for large binary payloads.

## API Documentation
Swagger UI is available at:
- http://localhost:8080/swagger-ui.html
- http://localhost:8080/v3/api-docs

## Authentication
The API uses JWT-based auth. Public endpoints are:
- /api/auth/register
- /api/auth/login
- /swagger-ui/**
- /v3/api-docs/**
- /actuator/health
- /actuator/info

All other endpoints require a valid bearer token.

## Resumable Upload Architecture
Client
  -> initiate upload
  -> upload chunks to /api/uploads/{uploadId}/parts/{partNumber}
  -> interruption / network failure
  -> query status via GET /api/uploads/{uploadId}
  -> upload missing parts only
  -> complete upload via POST /api/uploads/{uploadId}/complete

This pattern allows large files to be resumed without re-uploading already stored chunks.

## Local Setup
```bash
git clone <repo-url>
cd cloudvault
cp .env.example .env
docker compose up --build
```

The API should become available at:
- http://localhost:8080

## Running Tests
```bash
mvn test
```

## Example API Requests
### Register
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@example.com","password":"secret123"}'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"secret123"}'
```

### Create folder
```bash
curl -X POST http://localhost:8080/api/folders \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Projects","parentFolderId":null}'
```

### Upload file
```bash
curl -X POST http://localhost:8080/api/files/upload \
  -H "Authorization: Bearer <token>" \
  -F "file=@/path/to/report.pdf" \
  -F "folderId=1"
```

### Initiate multipart upload
```bash
curl -X POST http://localhost:8080/api/uploads/initiate \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"fileName":"large-video.mp4","fileSize":524288000,"contentType":"video/mp4","folderId":10,"partSize":10485760}'
```

## Design Decisions
- PostgreSQL stores metadata because it is excellent for relational constraints, auditability, and complex authorization rules.
- S3/MinIO stores binary objects because it is optimized for scale, object lifecycle, and large file payloads.
- Redis stores frequently accessed metadata to reduce repeated database queries while keeping the source of truth in PostgreSQL.
- Multipart uploads are used for large files and resilience, allowing retries of failed chunks and resumption after interruptions.
- JWT provides stateless authentication across API requests.
- Docker provides a reproducible local environment with Postgres, Redis, and MinIO.

## Notes
This project is designed to be runnable locally with Docker Compose and demonstrates a real backend architecture for a cloud file platform.
