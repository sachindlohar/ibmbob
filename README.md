# Bookstore Backend (Capstone)

REST API for an eCommerce bookstore, built with IBM Bob. Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, H2 (file DB).

## Run

```powershell
# Requires JDK 21+ and Maven 3.9+
$env:JWT_SECRET = "<at least 32 random characters>"
$env:ADMIN_EMAIL = "admin@example.com"   # this email registers as ADMIN
mvn test
mvn spring-boot:run                       # listens on 127.0.0.1:5000
```

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | /api/auth/register | - | `{email, password(12+)}`; email equal to `ADMIN_EMAIL` becomes admin |
| POST | /api/auth/login | - | returns `{token}` (JWT HS256, 1h) |
| GET | /api/books?q= | - | search title/author |
| GET | /api/books/{id} | - | book detail |
| POST/PUT/DELETE | /api/books[/{id}] | admin | manage catalog (`priceCents`, `stock`) |
| POST | /api/orders | user | `{items:[{bookId, quantity}]}`; atomic, stock-checked |
| GET | /api/orders | user | your order history |

## Security notes

- Passwords hashed with BCrypt; JWT algorithm pinned to HS256; secret from environment, app refuses to start if it is missing or under 32 chars.
- Role-based access: catalog writes require ADMIN; everything except register/login/catalog reads requires a valid token.
- JPA/JPQL parameter binding only; LIKE wildcards escaped; Bean Validation on every request body.
- Binds to 127.0.0.1; stateless (no cookies, so CSRF disabled by design); generic error messages, details logged server-side only.
- Order placement is a single transaction with an atomic conditional stock update, so stock cannot go negative or oversell under concurrency.
- Money stored as integer cents.
