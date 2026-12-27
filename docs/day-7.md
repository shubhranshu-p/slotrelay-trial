# Day 7: run it all, write the README, put it on GitHub

[Day 6](day-6.md) · [All days](README.md) · [Interview answers](interview.md)

**Goal:** a stranger can run your project from its README, and you can explain every resume line.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Run | The whole story from an empty database | 45 min |
| Write | Your README, then push | 2 h |
| Practise | [interview.md](interview.md), aloud | 60 min |
| Optional | The web page | 45 min |

## Watch

[How to push a project from IntelliJ to GitHub](https://www.youtube.com/watch?v=HM6CawhRvVQ) (Tech With James, 4 min)

## Build

1. Drop your database with `DROP DATABASE my_slotrelay;`, start the app and walk through the whole story: register, book, get refused, join the waitlist, cancel, get promoted. The reference's `requests.http` lists these steps in order.
2. Write your own README: what the project does, how to run it, the API table, and why you lock the row.
3. Push it to a new repository of your own. The passwords in `application.properties` are only for your own computer, so never reuse a real one there.

## Optional: add the web page

The page lets you show the project in a browser. It is plain HTML, CSS and JavaScript, so your tech stack stays the same.

1. Copy the `src/main/resources/static` folder from the reference. If it is not there yet, the page is still waiting in [pull request 1](https://github.com/shubhranshu-p/slotrelay-trial/pull/1).
2. In `SecurityConfig`, allow the four page addresses, or you will get a 401 instead of the page. Put this next to the other `permitAll` line:

```java
.requestMatchers("/", "/index.html", "/style.css", "/app.js").permitAll()
```

3. Open http://localhost:8080 in two tabs, and play Asha in one and Ravi in the other.

Say this in an interview: "The page only sends requests with the token and shows the answers. All the rules and the locking are in the backend."

## Check

Open the code behind each resume line and explain it aloud.

| Resume line | Show this |
| --- | --- |
| REST APIs for availability, reservations, cancellations and waitlist | The `controller` package |
| Secured using JWT authentication | `SecurityConfig` and `TokenService` |
| Transactional booking with pessimistic locking | `BookingService.book` and `SlotRepository.findByIdForUpdate` |
| FIFO waitlist | `WaitlistService.join` and `BookingService.cancel` |
| Concurrency tests using JUnit 5 | `BookingConcurrencyTest` |

## Before you stop

Close the code and answer these aloud:

- Can you open the code behind each resume line in under a minute?
- Can you explain the double booking problem without notes?

Then save your work:

```bash
git add .
git commit -m "Add README"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 6](day-6.md) · [All days](README.md) · [Interview answers](interview.md)
