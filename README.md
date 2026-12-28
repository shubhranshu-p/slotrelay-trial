# SlotRelay

A court booking and waitlist system. Many people can try to book the same court at the same moment, and exactly one of them gets it. The others can join a queue, and when a booking is cancelled the first person in the queue gets the slot automatically.

Built with Java 17, Spring Boot, Spring Security, MySQL and JUnit 5.

## Learn it by building it

New to Spring Boot? Start with **[the one week guide](docs/README.md)**. It needs only Java, and it has videos, daily steps, checks, help for common errors, interview answers and [77 practice interview questions](docs/interview-questions.md).

## How the resume points map to the code

| Resume point | Where to look |
|---|---|
| REST APIs for availability, reservations, cancellations and waitlist | `controller/` |
| Secured using JWT | `security/SecurityConfig.java` checks tokens, `security/TokenService.java` creates them |
| Transactional booking with pessimistic locking | `service/BookingService.java` and `findByIdForUpdate` in `repository/SlotRepository.java` |
| FIFO waitlist | `service/WaitlistService.java`, and `cancel` in `BookingService.java` |
| Swagger/OpenAPI, in the skills list | `config/OpenApiConfig.java`, and the page at `/swagger-ui.html` |
| Concurrency tests with JUnit 5 | `src/test/java/com/slotrelay/BookingConcurrencyTest.java` |

## Run it

### 1. Install Java 17

Install a Java 17 JDK, for example from [Adoptium](https://adoptium.net/temurin/releases/?version=17). Check it in a new terminal:

```
java -version
```

You do not need to install Maven. The `mvnw` file in this folder downloads it for you.

### 2. Start MySQL 8

Choose one:

- **You have MySQL installed.** Make sure it is running on port 3306.
- **You have a Mac with Homebrew.** Run `brew install mysql` and then `brew services start mysql`. Its root password is empty, so also run `export DB_PASSWORD=` before you start the app.
- **You have Docker.** Run `docker compose up -d` in this folder.

The app creates its own databases and tables. It logs in as `root` with the password `root`. If your password is different, set it in the same terminal before you start the app:

```
export DB_PASSWORD=your-password        # Mac or Linux
$env:DB_PASSWORD="your-password"        # Windows PowerShell
```

### 3. Start the app

```
./mvnw spring-boot:run          # Mac or Linux
.\mvnw.cmd spring-boot:run      # Windows
```

It is ready when you see `Started SlotRelayApplication`. It runs at http://localhost:8080. Open that address in your browser to see the web page. On the first start it creates two courts with slots for the next seven days, and an admin user (`admin@slotrelay.test`, password `admin12345`).

### 4. Try it

The easiest way is the web page at http://localhost:8080. Play both people yourself, in two tabs:

1. In the first tab, create an account for Asha and book a slot.
2. In a second tab, create an account for Ravi. Each tab remembers its own login. Asha's slot now says "Join waitlist". Click it.
3. In Asha's tab, cancel the booking.
4. Watch Ravi's tab. Within 5 seconds the slot says "Yours".

To try the API in the browser, open http://localhost:8080/swagger-ui.html. Run `POST /api/auth/register`, copy the token from the answer, press **Authorize** and paste it.

You can also use `requests.http`, which walks through the whole story: Asha books, Ravi is refused, Ravi joins the waitlist, Asha cancels, Ravi gets the slot.

Or use a Mac, Linux or Git Bash terminal:

```bash
# Register. The answer contains a token.
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Asha","email":"asha@example.com","password":"password123"}'

TOKEN=paste-the-token-here

# Book slot 1
curl -X POST localhost:8080/api/bookings -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"slotId":1}'

# See your bookings
curl localhost:8080/api/bookings -H "Authorization: Bearer $TOKEN"
```

### 5. Run the tests

MySQL must be running. The tests use a separate database, `slotrelay_test`, and empty it before each test.

```
./mvnw test
```

## API

The app also shows this list as a Swagger page at http://localhost:8080/swagger-ui.html.

Send `Authorization: Bearer <token>` with everything except register and login. Tokens last 60 minutes.

| Method and path | Body | What it does |
|---|---|---|
| `POST /api/auth/register` | `name`, `email`, `password` | Creates a user and returns a token |
| `POST /api/auth/login` | `email`, `password` | Returns a token |
| `GET /api/courts` | | Lists the courts |
| `GET /api/courts/{id}/slots?date=2026-12-27` | | Shows each slot of that day as AVAILABLE or BOOKED |
| `POST /api/bookings` | `slotId` | Books a slot |
| `GET /api/bookings` | | Lists your bookings |
| `DELETE /api/bookings/{id}` | | Cancels your booking |
| `POST /api/waitlist` | `slotId` | Joins the queue for a booked slot |
| `GET /api/waitlist` | | Shows your places in the queues |
| `DELETE /api/waitlist/{id}` | | Leaves a queue |
| `POST /api/courts` (admin) | `name` | Adds a court |
| `POST /api/courts/{id}/slots` (admin) | `date` | Creates that day's slots |

| Status | Meaning |
|---|---|
| 400 | Something in the request is missing or badly formed |
| 401 | No valid token, or a wrong email or password |
| 403 | Only an admin may do this |
| 404 | It does not exist, or it belongs to someone else |
| 409 | The rules do not allow it right now, for example the slot is already booked |

## How a request travels

```
request -> SecurityConfig -> controller -> service -> repository -> MySQL
           is the token      reads the     applies     runs the
           valid?            request       the rules   SQL
```

| Folder | What is in it |
|---|---|
| `entity` | Classes that match the database tables |
| `repository` | Database queries. Spring writes the code for them |
| `service` | The rules. This is where the interesting code is |
| `controller` | The URLs |
| `dto` | The shape of the JSON that goes in and out |
| `security` | Login tokens and who may call what |
| `exception` | Turns errors into JSON answers |
| `config` | Creates the starting data, and names the API for the Swagger page |
| `static` (in `resources`) | The web page |

A good reading order: `schema.sql`, `Slot`, `SlotRepository`, `BookingService`, `WaitlistService`, `BookingConcurrencyTest`, and the rest after that.

## The web page

The page is only a face for the API. Every rule is still checked in the Java code. It is plain HTML, CSS and JavaScript, with nothing extra to install. Spring Boot serves any file in `src/main/resources/static` by itself.

| File | What it does |
|---|---|
| `index.html` | What is on the page: two forms, the slots and your two lists |
| `style.css` | How it looks. The colours are at the top |
| `app.js` | What happens when you click |

This is what happens when you click **Book**:

```
click -> bookSlot() -> callApi() -> POST /api/bookings -> BookingController -> BookingService
                                                                                    |
page is drawn again <- refresh() <- message is shown <- 201 (booked) or 409 (taken) <
```

In `app.js`, start with `callApi`. It adds the token to every request, and it turns an error from the backend into a message you can read. The rest of the file uses it.

The first start creates slots for seven days. For later days, log in as the admin, pick a day and click **Add slots for this day**.

## The main idea: no double bookings

Without protection, this can happen:

| Asha's request | Ravi's request |
|---|---|
| Reads slot 1: AVAILABLE | |
| | Reads slot 1: AVAILABLE |
| Saves a booking | |
| | Saves a booking. The slot is now booked twice |

SlotRelay makes each request lock the slot's row before reading it, using `SELECT ... FOR UPDATE`:

| Asha's request | Ravi's request |
|---|---|
| Locks slot 1 and reads AVAILABLE | |
| | Tries to lock slot 1 and has to wait |
| Saves the booking. The transaction ends and the lock opens | |
| | Gets the lock, reads BOOKED, and answers 409 |

It is called *pessimistic* because it assumes that a clash will happen and locks first. Only that one row is locked, so people booking other slots do not wait.

**The waitlist** uses the same lock. People join one at a time, so the lowest id is always the person who joined first. Cancelling and giving the slot to that person happen in one transaction, so nobody can take the slot in between.

**See it for yourself:** delete the `@Lock` line in `SlotRepository.java` and run the tests. The concurrency tests fail. Put it back and they pass.

## Choices you can change

- Slots are one hour long, from 06:00 to 22:00 (`CourtService`).
- A cancellation books the first person waiting automatically, without asking them.
- A slot cannot be booked or cancelled once it has started.
- There are two roles, USER and ADMIN.
- The secret and passwords in `application.properties` are for your own computer only. Set `JWT_SECRET`, `DB_PASSWORD` and `ADMIN_PASSWORD` anywhere else.
- Spring Boot 3.5 is used because it comes with JUnit 5. Spring Boot 4 comes with JUnit 6. Free updates for 3.5 have ended, so choose version 4 for a real product.
