# Day 6: tests that prove it

[Day 5](day-5.md) · [All days](README.md) · [Day 7](day-7.md)

**Goal:** one command proves that 50 simultaneous bookings give exactly one winner.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Watch | Three videos | 45 min |
| Read | New ideas | 15 min |
| Build | The steps below | 2 h 30 min |
| Finish | Run the check, break it on purpose and commit | 30 min |

## Watch

- [Java Unit Testing with JUnit](https://www.youtube.com/watch?v=vZm0lHciFsQ) (Coding with John, 22 min)
- [Java ExecutorService, Part 1](https://www.youtube.com/watch?v=6Oo-9Can3H8) (Defog Tech, 10 min)
- [CountDownLatch Complete Understanding](https://www.youtube.com/watch?v=4qMpUt3EO3o) (Lazy Programmer, 11 min)

## New ideas

- **JUnit 5** runs every method marked `@Test` and tells you which ones fail.
- **`@BeforeEach`** marks a method that runs before every test, to start from a clean state.
- **An assertion** is a check, such as `assertThat(succeeded).hasSize(1)`. If it is not true, the test fails.
- **`@SpringBootTest`** starts your whole app for the test, so it works with the real MySQL.
- **A thread** is a worker inside your program. Many threads work at the same time.
- **An ExecutorService** is a team of threads that you hand tasks to.
- **A CountDownLatch** is a starting gate. Every thread waits at it, and when it opens they all run together.
- **A Future** is a receipt for a task. You use it later to collect the result or the error.

## Build

1. Copy `application-test.properties` and use the database name `my_slotrelay_test`. The tests delete all rows, so they need their own database.
2. Write `IntegrationTest`, the shared base class that starts the app and empties the tables before each test.
3. Write `BookingConcurrencyTest`. Its core is this helper, shortened here:

```java
ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
CountDownLatch gate = new CountDownLatch(1);
for (Callable<T> task : tasks) {
    futures.add(pool.submit(() -> {
        gate.await();          // wait at the gate
        return task.call();    // then try to book
    }));
}
gate.countDown();              // open the gate: all go together
```

4. Collect the results. A `ConflictException` is an expected "no". Any other error must fail the test.
5. Check two things: exactly one attempt succeeded, and the database holds exactly one `CONFIRMED` booking.
6. Add the other two concurrency tests: the same booking cancelled four times at once, and 20 people joining the waitlist at once.
7. Write `ApiFlowTest`, which checks the normal story and the security rules.

## Check

```bash
./mvnw test
```

- [ ] 9 tests run and none fail (the reference has 11, because one checks its web page and one its Swagger page)
- [ ] Delete the `@Lock` line in `SlotRepository`: all three concurrency tests fail
- [ ] Put it back: everything passes again

Do not skip the second check. A test that cannot fail proves nothing, and this is a strong story for an interview.

## Before you stop

Close the code and answer these aloud:

- What does the starting gate do in the test?
- Why does the test use a real MySQL?
- How do you know that the test can fail?

Then save your work:

```bash
git add .
git commit -m "Add API and concurrency tests"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 5](day-5.md) · [All days](README.md) · [Day 7](day-7.md)
