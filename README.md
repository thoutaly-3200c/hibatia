# CollegeConnect — User & Identity Service

Spring Boot 3 · Java 17 · MySQL + MongoDB + Redis

---

## Quick Start

### 1. Clone & Configure

```bash
cp .env.example .env
# Edit .env with your values
```

### 2. Run with Docker Compose

```bash
docker-compose up -d
```

This starts:
- MySQL 8.2 on port **3306**
- MongoDB 7.0 on port **27017**
- Redis 7.2 on port **6379**
- User Service on port **8080**

### 3. Run Locally (dev)

```bash
# Start databases only
docker-compose up -d mysql mongodb redis

# Run the app
mvn spring-boot:run
```

---

## Environment Variables

| Variable | Description | Default |
|---|---|---|
| `MYSQL_HOST` | MySQL host | `localhost` |
| `MYSQL_USER` | MySQL username | `root` |
| `MYSQL_PASSWORD` | MySQL password | `password` |
| `MONGO_HOST` | MongoDB host | `localhost` |
| `REDIS_HOST` | Redis host | `localhost` |
| `JWT_SECRET` | JWT signing secret (min 32 chars) | ⚠️ Change this |
| `MAIL_USERNAME` | SMTP email address | — |
| `MAIL_PASSWORD` | SMTP password / App password | — |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name | — |
| `CLOUDINARY_API_KEY` | Cloudinary API key | — |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret | — |

---

## API Endpoints

### Authentication

| Method | URL | Auth | Description |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Register new account |
| POST | `/api/v1/auth/verify-email` | Public | Verify email with OTP |
| POST | `/api/v1/auth/login` | Public | Login, get JWT |
| POST | `/api/v1/auth/refresh` | Public | Refresh access token |
| POST | `/api/v1/auth/logout` | JWT | Logout |
| POST | `/api/v1/auth/forgot-password` | Public | Send reset email |
| POST | `/api/v1/auth/reset-password` | Token | Reset password |

### Profile

| Method | URL | Auth | Description |
|---|---|---|---|
| GET | `/api/v1/profile/me` | JWT | Get own profile |
| PATCH | `/api/v1/profile/me` | JWT | Update profile |
| POST | `/api/v1/profile/me/avatar` | JWT | Upload avatar |
| DELETE | `/api/v1/profile/me` | JWT | Delete account |
| GET | `/api/v1/profile/:username` | Public | View any profile |

### Follows

| Method | URL | Auth | Description |
|---|---|---|---|
| POST | `/api/v1/users/:id/follow` | JWT | Follow a user |
| DELETE | `/api/v1/users/:id/follow` | JWT | Unfollow |
| POST | `/api/v1/users/:id/block` | JWT | Block user |
| DELETE | `/api/v1/users/:id/block` | JWT | Unblock |
| GET | `/api/v1/users/:id/followers` | Public | List followers |
| GET | `/api/v1/users/:id/following` | Public | List following |

### Verification

| Method | URL | Auth | Description |
|---|---|---|---|
| POST | `/api/v1/verification/submit` | JWT | Submit document |
| GET | `/api/v1/verification/status` | JWT | Check status |
| GET | `/api/v1/admin/verifications` | Admin | List pending |
| PATCH | `/api/v1/admin/verifications/:id` | Admin | Approve/reject |

---

## Project Structure

```
src/
└── main/
    ├── java/com/collegeconnect/user/
    │   ├── UserServiceApplication.java
    │   ├── config/
    │   │   ├── SecurityConfig.java        # Spring Security + JWT filter
    │   │   └── RedisConfig.java
    │   ├── controller/
    │   │   ├── AuthController.java
    │   │   ├── ProfileController.java
    │   │   ├── FollowController.java
    │   │   └── VerificationController.java
    │   ├── dto/
    │   │   ├── request/                   # Validated input DTOs
    │   │   └── response/                  # API response DTOs
    │   ├── entity/
    │   │   ├── User.java                  # MySQL — JPA entity
    │   │   ├── UserVerification.java      # MySQL — JPA entity
    │   │   ├── UserFollow.java            # MySQL — JPA entity
    │   │   ├── UserBlock.java             # MySQL — JPA entity
    │   │   └── UserActivity.java          # MongoDB document
    │   ├── exception/
    │   │   ├── GlobalExceptionHandler.java
    │   │   └── [Custom exceptions]
    │   ├── repository/
    │   │   ├── UserRepository.java
    │   │   ├── UserVerificationRepository.java
    │   │   ├── UserFollowRepository.java
    │   │   ├── UserBlockRepository.java
    │   │   └── UserActivityRepository.java  # MongoDB
    │   ├── security/
    │   │   ├── JwtTokenProvider.java       # Token generation + parsing
    │   │   ├── JwtAuthenticationFilter.java
    │   │   └── UserDetailsServiceImpl.java
    │   └── service/
    │       ├── AuthService.java            # Register, login, OTP, password reset
    │       ├── UserProfileService.java     # Profile CRUD + avatar
    │       ├── FollowService.java          # Follow/unfollow/block
    │       ├── VerificationService.java    # Academic verification
    │       ├── EmailService.java           # Async email sending
    │       └── CloudinaryService.java      # Image uploads
    └── resources/
        ├── application.yml
        └── db/migration/
            └── V1__initial_schema.sql     # Flyway migration
```

---

## Database Design

| Store | What | Why |
|---|---|---|
| **MySQL** | Users, follows, blocks, verifications | Relational data, strong consistency |
| **MongoDB** | User activity log | High-volume writes, flexible schema |
| **Redis** | OTPs, JWT refresh tokens, blacklist | TTL support, fast key-value |

---

## Running Tests

```bash
mvn test
```

---

## Next Services to Build

1. **Community Service** — communities, memberships, roles
2. **Content Service** — posts, videos, articles, resources
3. **Topic Service** — learning topics, modules
4. **Project Service** — collaboration projects, milestones
5. **Q&A Service** — questions, answers, voting
6. **Event Service** — events, announcements
7. **Feed Service** — timelines using activity data from MongoDB
8. **Notification Service** — real-time alerts
