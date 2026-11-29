# 3-Minute Video Script: Building the Bookstore Backend with IBM Bob

Tip: record your screen (Teams/Zoom/OBS or Win+Alt+R), then upload via Attach file > From device. Paste your GitHub URL in the text field.
Say what really happened in YOUR Bob session. Edit the lines marked <...> to match.

## Before recording
- Two PowerShell windows open in `bookstore-backend`, large font.
- Bob open with your Plan and Agent conversations visible.
- Delete the `data/` folder for a clean database (otherwise the register calls fail with a conflict).
- In window 1 set: `$env:JWT_SECRET` (32+ chars) and `$env:ADMIN_EMAIL = "admin@example.com"`, then `mvn spring-boot:run`.

## 0:00-0:15 Intro
"Hi, I'm Sachin Lohar. For my Applied AI Specialist capstone I built the backend for an eCommerce bookstore in Java and Spring Boot, using IBM Bob as my agentic IDE. I'll show how I went from a prompt to a tested, running API."
Screen: Bob open on the project.

## 0:15-0:40 Step 1: Plan
"I started in Plan mode and described the requirements: book catalog, user accounts, and orders. Bob proposed the architecture and endpoints, and I reviewed them before any code was written."
Screen: Plan-mode conversation with the endpoint list.

## 0:40-1:05 Step 2: Implement
"Then I switched to Agent mode. Bob generated the Maven project: JPA entities, repositories, services, REST controllers, and DTOs with validation."
Screen: package tree (`model`, `repository`, `service`, `controller`, `config`), open `OrderService.java`.
Highlight: "Order placement is one transaction with an atomic stock update, so stock can't go negative and a failed line rolls back the whole order."

## 1:05-1:25 Step 3: Security
"Bob applied our security rules: JWT authentication with admin and customer roles, BCrypt password hashing, no hardcoded secrets, input validation, localhost binding, and generic error messages."
Screen: `SecurityConfig.java`, `application.properties` (secret comes from environment), `.env.example`.

## 1:25-1:40 Step 4: Tests
"Bob wrote integration tests for auth, admin-only access, overselling and rollback. I ran `mvn test` and all 6 pass. One important change I made with IBM Bob was implementing JWT-based authentication and role-based access control. This ensures that only authorized users can access protected APIs, and only administrators can add or manage books. I also verified the functionality through API testing."
Screen: window 1 -> `mvn test` -> "Tests run: 6, Failures: 0".

## 1:40-2:50 Step 5: Live demo (window 2)
The server is already running in window 1 ("Started BookstoreApplication"). Run these in order.

**5a. Catalog is public and empty**
```powershell
$b = "http://localhost:5000"
$j = "application/json"
$response = Invoke-WebRequest "$b/api/books" -UseBasicParsing
Write-Host "HTTP Status:" $response.StatusCode      # 200
Write-Host "Response:" $response.Content            # []
```
Say: "No token needed to browse the catalog. It's empty, so the response is an empty list."

**5b. Register and log in**
```powershell
Invoke-RestMethod -Method Post "$b/api/auth/register" -ContentType $j -Body '{"email":"admin@example.com","password":"AdminPass12345"}'
Invoke-RestMethod -Method Post "$b/api/auth/register" -ContentType $j -Body '{"email":"user@example.com","password":"UserPass123456"}'

$admin = (Invoke-RestMethod -Method Post "$b/api/auth/login" -ContentType $j -Body '{"email":"admin@example.com","password":"AdminPass12345"}').token
Write-Host "Admin login successful"
$user = (Invoke-RestMethod -Method Post "$b/api/auth/login" -ContentType $j -Body '{"email":"user@example.com","password":"UserPass123456"}').token
Write-Host "Customer login successful"
```
Say: "The email set as ADMIN_EMAIL gets the ADMIN role, everyone else is a CUSTOMER. Login returns a JWT."
Expected: `admin@example.com ADMIN` (id 1) and `user@example.com CUSTOMER` (id 2).

**5c. Admin adds a book, catalog shows it**
```powershell
$book = Invoke-RestMethod -Method Post "$b/api/books" -ContentType $j -Headers @{Authorization="Bearer $admin"} -Body '{"title":"Clean Code","author":"Robert Martin","isbn":"9780132350884","priceCents":3999,"stock":3}'
$book
Invoke-RestMethod "$b/api/books"
$bookId = $book.id
```
Say: "Only the admin token can create books. Money is stored as integer cents, so 3999 is $39.99."
Expected: book id 1, stock 3.

**5d. Customer places an order, stock drops**
```powershell
Invoke-RestMethod -Method Post "$b/api/orders" -ContentType $j -Headers @{Authorization="Bearer $user"} -Body "{`"items`":[{`"bookId`":$bookId,`"quantity`":2}]}"
Invoke-RestMethod "$b/api/books/$bookId"
```
Say: "The order total is 7998 cents, 2 x 3999, and stock dropped from 3 to 1 in the same transaction."
Expected: order id 1, `totalCents` 7998; book `stock` 1.

**5e. Security checks (say "expected failure" before each)**
```powershell
# Customer cannot add a book -> 403
Invoke-RestMethod -Method Post "$b/api/books" -ContentType $j -Headers @{Authorization="Bearer $user"} -Body '{"title":"X","author":"Y","isbn":"1234567890","priceCents":1,"stock":1}'

# Order more than the remaining stock (1) -> error, nothing is oversold
Invoke-RestMethod -Method Post "$b/api/orders" -ContentType $j -Headers @{Authorization="Bearer $user"} -Body "{`"items`":[{`"bookId`":$bookId,`"quantity`":5}]}"
Invoke-RestMethod "$b/api/books/$bookId"     # stock is still 1

# No token -> 401
Invoke-RestMethod "$b/api/orders"
```
Say: "Role checks, stock protection with rollback, and authentication are all enforced on the server."

If you are short on time, skip 5a and the first and last checks in 5e, but keep the oversell check.

## 2:50-3:00 Wrap-up
"The code is on GitHub with a README documenting the endpoints. Agentic tools sped me up, and reviewing each step kept me in control. The link is in my submission. Thanks!"
Screen: GitHub repo page with README.

## Publishing to GitHub
```powershell
cd bookstore-backend
git init
git add .
git commit -m "Bookstore backend"
git branch -M main
git remote add origin https://github.com/<you>/<repo>.git
git push -u origin main
```
Confirm `.env`, `data/` and `target/` are NOT committed (all are in `.gitignore`).
