# Tomato Live

A real-time food delivery order management and rider dispatch backend built using Java and Spring Boot.

## Tech Stack

- Java 21
- Spring Boot 4
- Spring Security and JWT
- Spring Data JPA
- MySQL
- Server-Sent Events (SSE)
- Groq API for AI support
- Swagger / OpenAPI
- Maven

## Core Features

- Role-based JWT authentication.
- Idempotent order creation.
- Order lifecycle and status validation.
- Automatic nearest-rider dispatch.
- Rider offers with 30-second expiration.
- Rider capacity management and concurrency protection.
- Automatic rider offline detection after 60 seconds.
- Real-time order tracking using SSE.
- Rider location updates and ETA calculation.
- HMAC-signed payment webhook with duplicate event protection.
- AI-powered delivery support using actual order information.
- Centralized API exception handling.

### Rate Limiting (Bonus Feature)

Tomato Live implements an in-memory rate-limiting filter to protect frequently accessed APIs from excessive requests.

| Endpoint | Limit | Time Window |
|---|---:|---|
| `POST /api/orders` | 10 requests | 60 seconds |
| `POST /api/riders/{id}/location` | 60 requests | 60 seconds |

**Behavior:**
- Limits requests based on client IP and endpoint.
- Returns HTTP `429 Too Many Requests` when the limit is exceeded.
- Includes `X-RateLimit-Limit` and `X-RateLimit-Remaining` response headers.
- Uses a concurrent map to track request counts safely.

**Limitation:** Rate-limit counters are stored in application memory. They reset when the application restarts and are not shared across multiple server instances.


## Prerequisites

- Java 21
- Maven
- MySQL
- Groq API key (for AI support)

## Database Setup

Create a MySQL database:

```sql
CREATE DATABASE tomato_live;
```

Configure your database credentials through environment variables.

## Environment Variables

Configure the following variables before starting the application:

| Variable | Description |
|---|---|
| DB_USERNAME | MySQL username |
| DB_PASSWORD | MySQL password |
| JWT_SECRET | JWT signing secret (minimum 32 bytes) |
| GROQ_API_KEY | Groq API key |

Refer to `.env.example` for the required variable names.

## Run Locally

Clone the repository:

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
cd tomato-live
```

Build the application:

```bash
mvn clean install
```

Run:

```bash
mvn spring-boot:run
```

The application runs at:

`http://localhost:8080`

## API Documentation

Swagger UI:

`http://localhost:8080/docs`

## Main API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create an order |
| GET | `/api/orders/{id}` | Get order details |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}/track` | Subscribe to live tracking |
| POST | `/api/riders/{id}/location` | Update rider location |
| GET | `/api/riders/{id}/offers` | Get rider offers |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept an offer |
| POST | `/api/eval/actors` | Create evaluation actors |
| POST | `/api/payments/webhook` | Process payment webhook |
| POST | `/api/ai/support` | AI delivery support |

## Order Lifecycle

`PLACED → ACCEPTED → READY → PICKED_UP → DELIVERED`

Orders can also be cancelled where the transition rules permit.

## Testing

The following scenarios were manually tested:

- Concurrent offer acceptance.
- Rider capacity restrictions.
- Payment webhook signature verification.
- Duplicate payment event protection.
- SSE tracking updates.
- Offer expiration and automatic reassignment.
- Rider offline detection.
- API validation and error handling.

## Known Limitations

- ETA uses straight-line distance and an assumed average speed rather than live road-routing data.
- Rider locations and dispatch data are stored using the configured MySQL persistence layer.

## Project Status

Core backend features implemented. Refer to the API documentation and test results for details.