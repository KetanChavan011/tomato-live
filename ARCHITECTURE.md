# Tomato Live — System Architecture

## 1. Overview

Tomato Live is a Spring Boot REST API backend for food delivery management. It handles order creation, rider assignment, payment verification, and real-time delivery tracking.

## 2. Technology Architecture

```mermaid
flowchart TD
    Client[Postman / API Client]
    Security[Spring Security + JWT]
    Controller[REST Controllers]
    Service[Business Services]
    Repository[Spring Data JPA]
    DB[(MySQL Database)]
    SSE[SSE Tracking]
    Groq[Groq AI API]
    Webhook[Payment Webhook]

    Client --> Security
    Security --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> DB
    Service --> SSE
    Service --> Groq
    Client --> Webhook
    Webhook --> Service
```

## 3. Main Components

| Component | Responsibility |
|---|---|
| Controllers | Handle incoming HTTP requests |
| Security | JWT authentication and role-based authorization |
| Services | Implement business logic |
| Repositories | Database access using Spring Data JPA |
| Entities | Represent persistent database records |
| TrackingService | Manage SSE connections and send live events |
| DispatchService | Find eligible riders and create offers |
| OfferExpiryService | Expire pending offers |
| RiderStatusService | Mark inactive riders unavailable |
| PaymentWebhookService | Verify payment signatures and process events |
| AiSupportService | Retrieve order information and generate AI support responses |
| EtaService | Estimate delivery time using rider and customer coordinates |

## 4. Database Entities

### Customer
Stores customer information and delivery coordinates.

### Restaurant
Stores restaurant information and location.

### Rider
Stores rider information, current coordinates, availability, capacity, active order count, and last location update.

### Order
Stores customer, restaurant, total amount, order status, assigned rider, idempotency key, and payment information.

### RiderOffer
Stores rider offers, associated orders, offer status, creation time, and expiration time.

## 5. Order Dispatch Workflow

```mermaid
flowchart TD
    A[Order Created] --> B[Order Status: PLACED]
    B --> C[Restaurant Accepts Order]
    C --> D[Order Status: ACCEPTED]
    D --> E[Restaurant Marks Order READY]
    E --> F[Dispatch Service]
    F --> G[Find Eligible Riders]
    G --> H[Select Nearest Rider]
    H --> I[Create Rider Offer]
    I --> J{Offer Accepted Within 30 Seconds?}
    J -->|Yes| K[Assign Rider to Order]
    J -->|No| L[Expire Offer]
    L --> M[Dispatch to Next Eligible Rider]
    M --> I
    K --> N[Order Picked Up]
    N --> O[Order Delivered]
```

## 6. Concurrency Handling

Pessimistic database locking is used during offer acceptance to protect order, offer, and rider records.

The acceptance workflow:
1. Lock the order record.
2. Lock the rider offer.
3. Verify the offer is pending and has not expired.
4. Verify the order is not already assigned.
5. Lock the rider record.
6. Check rider availability and capacity.
7. Assign the rider and update the active order count.

This prevents multiple riders from successfully accepting the same order and protects rider capacity during concurrent assignments.

## 7. Real-Time Tracking

Server-Sent Events (SSE) are exposed through:

`GET /api/orders/{id}/track`

The backend sends:
- `ORDER_STATUS`
- `RIDER_LOCATION`
- `ETA_UPDATE`

TrackingService maintains active SSE connections and broadcasts updates to subscribed clients.

## 8. Payment Processing

The payment webhook:
1. Receives the payment event.
2. Verifies the HMAC-SHA256 signature.
3. Checks the event timestamp.
4. Validates the order ID and payment amount.
5. Prevents duplicate processing using the payment event ID.
6. Updates the order payment status.

## 9. AI Support Workflow

AiSupportService uses the Groq API with tool calling.

1. Receives an order ID and customer question.
2. The AI requests order details through the `get_order_details` tool.
3. The backend retrieves actual order information from MySQL.
4. The information is provided to the AI.
5. The AI returns a response and classifies the possible delivery delay reason.

The backend remains responsible for retrieving actual order information.

## 10. Design Decisions and Trade-offs

- MySQL is used for persistent storage.
- Spring Data JPA handles database operations.
- SSE provides one-way server-to-client real-time updates.
- Rider distance is calculated using the Haversine formula.
- ETA uses straight-line distance and an assumed average speed of 25 km/h.
- Scheduled tasks handle offer expiration and rider inactivity.
- Pessimistic locking protects critical assignment operations.

## 11. Security

- JWT-based authentication.
- Role-based access control.
- HMAC-SHA256 payment webhook verification.
- Environment variables for sensitive configuration.
