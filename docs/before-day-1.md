# Before day 1

[All days](README.md) · [Day 1](day-1.md)

Do this the evening before. It takes about an hour, plus downloads.

## Install

- [ ] JDK 17 ([video for Mac](https://www.youtube.com/watch?v=SdKIBGnkhDY), 3 min)
- [ ] MySQL ([video for Mac with Homebrew](https://www.youtube.com/watch?v=1K4m6m5y9Oo), 6 min)
- [ ] IntelliJ IDEA, the free version is enough ([video for Mac](https://www.youtube.com/watch?v=hB2jYhtnsKE), 8 min)
- [ ] Git and a GitHub account
- [ ] Postman, for calling your API by clicking instead of typing `curl` commands

Check in a new terminal:

```bash
java -version      # should say 17
git --version
mysql -u root      # add -p if you set a password; type exit to leave
```

## Run the finished project once

See where you are going before you start. Follow "Run it" in the [main README](../README.md), book a slot, then stop the app with Ctrl+C.

The finished code in this repository is called **the reference** in this guide. You will build your own version in a new project beside it.

## Java you will meet

You know Java, but these newer parts appear often. Watch only the ones that are new to you.

| Java feature | Where you meet it | Video |
| --- | --- | --- |
| Records: short classes that only carry data | The `dto` package, day 2 | [Records In Java](https://www.youtube.com/watch?v=gJ9DYC-jswo) (14 min) |
| Lambdas: small functions written with `->` | `SecurityConfig`, `orElseThrow`, the tests | [Lambda Expressions in Java](https://www.youtube.com/watch?v=tj5sLSFjVj4) (13 min) |
| `Optional`: a box that may be empty | Every "find one" in the repositories | [Optionals In Java](https://www.youtube.com/watch?v=vKVzRbsMnTQ) (16 min) |

All three videos are by Coding with John.

## Spring Boot in plain words

Think of your application as a restaurant.

| Word | What it means | In the restaurant |
| --- | --- | --- |
| Spring Boot | A toolkit that starts a web server and connects the parts for you | The building, with power and water already on |
| REST API | Web addresses that other programs call to read or change data | The menu |
| Controller | The class that receives a request and sends the reply | The waiter |
| Service | The class that holds the rules | The chef |
| Repository | The interface that reads and writes the database | The storekeeper |
| Entity | A Java class that matches one table; one object is one row | A labelled box on the shelf |
| DTO | A small object with only the data a request or reply needs | The order slip |
| Bean | An object that Spring creates and keeps for you | A staff member on duty |
| Dependency injection | Spring hands each class the beans it asks for in its constructor | The manager introducing the waiter to the chef |
| Transaction | A group of database steps that all happen or none do | An order is paid and served, or cancelled |
| JWT | A signed text token that proves who you are after login | A wristband given at the door |

An **annotation** is a label starting with `@` that tells Spring what a class or method is for. For example, `@RestController` marks a controller and `@Service` marks a service.

You do not need to memorise this. Come back to it whenever a word is unclear.

## What you are building

SlotRelay is one Spring Boot 3.5 application in the package `com.slotrelay`. The booking rules live in the services, and that is where you will spend most of your effort.

```
request -> Spring Security -> controller -> service -> repository -> MySQL
           is the token       reads the    applies    runs the      stores rows,
           valid?             request      the rules  SQL           holds the locks
```

The five tables are `users`, `courts`, `slots`, `bookings` and `waitlist_entries`. A slot is one court for one hour, and its row is what gets locked.

| Endpoint | Who | Purpose | Day |
| --- | --- | --- | --- |
| `GET /api/courts` | Logged in | List courts | 2 |
| `GET /api/courts/{id}/slots?date=` | Logged in | Availability for a day | 2 |
| `POST /api/courts` | Admin | Add a court | 2 |
| `POST /api/courts/{id}/slots` | Admin | Create a day's slots | 2 |
| `POST /api/auth/register`, `POST /api/auth/login` | Anyone | Sign up, get a token | 3 |
| `POST /api/bookings`, `GET /api/bookings` | Logged in | Book, list my bookings | 4 |
| `DELETE /api/bookings/{id}` | Logged in | Cancel | 4 |
| `POST /api/waitlist`, `GET /api/waitlist` | Logged in | Join, list my entries | 5 |
| `DELETE /api/waitlist/{id}` | Logged in | Leave the waitlist | 5 |

Logins arrive on day 3. Until then, every address is open to anyone.
