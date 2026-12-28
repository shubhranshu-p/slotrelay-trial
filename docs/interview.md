# Explain it in an interview

[All days](README.md)

Practise saying each answer aloud without the page.

Want more? [77 interview questions](interview-questions.md) also covers Java, Spring, MySQL and system design.

## How does a double booking happen?

Booking is two steps: check that the slot is free, then save the booking. If two requests both check before either saves, both see a free slot and both save. This is a race condition: the result depends on timing.

`@Transactional` alone does not fix it. A transaction makes your own steps succeed or fail together. It does not stop another transaction from reading the same row in between.

```mermaid
sequenceDiagram
    participant A as Asha's request
    participant S as Slot row in MySQL
    participant B as Ravi's request
    A->>S: SELECT ... FOR UPDATE (gets the lock)
    B->>S: SELECT ... FOR UPDATE (has to wait)
    S-->>A: AVAILABLE
    A->>S: save the booking and commit (lock opens)
    S-->>B: BOOKED
    Note over B: answers 409 Conflict
```

Without the lock, both requests would read AVAILABLE, and both would save a booking.

## How does the row lock prevent it?

Booking, cancelling, joining and leaving the waitlist all start by loading the slot with `findByIdForUpdate`, which runs `SELECT ... FOR UPDATE`. MySQL gives that row's lock to one transaction at a time. The second request waits at that line until the first commits or rolls back, and only then reads the status.

Three details interviewers ask about:

- **Check after locking.** A status read before taking the lock may be out of date.
- **Only one slot is blocked.** Bookings for other slots lock other rows, so they carry on.
- **Why READ_COMMITTED?** MySQL's default, [REPEATABLE READ](https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html), keeps showing a transaction the data as it was at its first ordinary read. `cancel` reads the slot id before it takes the lock. With the default, a second cancel that had waited would still see the booking as `CONFIRMED`, and would promote a second person. READ_COMMITTED makes each read fresh. Switch it back in `BookingService` and the double cancel test fails.

**Why pessimistic, not optimistic?** Optimistic locking lets both proceed, then rejects the loser at save time through a version column. It suits rare conflicts. People do compete for popular slots, so waiting briefly and then giving a clear answer is simpler than failing and retrying. The cost is that requests for the same slot queue up, so keep the transaction short.

## How does the waitlist keep its order?

Joining the waitlist takes the same slot lock before inserting the entry. Two people joining one slot therefore insert one after the other, and the auto increment `id` records that order. The first in line is the WAITING entry with the smallest id.

The id is safer than a timestamp, because two timestamps can be equal. "First" means first to get the lock, which can differ slightly from who clicked first.

A cancellation locks the slot, cancels the booking and books the first waiting person, all in one transaction. The slot becomes AVAILABLE only if nobody waits, so a newcomer cannot slip in ahead of the queue.

## How does the concurrency test work?

The test creates 50 users and gives each one a thread. All 50 threads wait at a `CountDownLatch`, which works like a starting gate. When it opens, they all try to book the same slot.

The test then checks that exactly one attempt succeeded, and that the database holds exactly one `CONFIRMED` booking. The other 49 must fail with `ConflictException`. Any other error fails the test.

Three details interviewers ask about:

- **Why a real MySQL?** The lock lives in the database, so a fake one would not test it.
- **Why is the test itself not `@Transactional`?** Its data would stay uncommitted, and the other threads could not see it.
- **How do you know the test works?** Without the `@Lock` line it fails. With the line it passes.

Be ready for one honest limit. Spring Boot's connection pool allows 10 database connections by default, so at most 10 of the 50 threads compete inside MySQL at any moment. A test like this gives strong evidence. The reason it is correct is the lock.


## Short questions

| Question | Short answer |
| --- | --- |
| Why Spring Boot? | It starts the web server and connects the parts, so I write mostly the rules |
| Why MySQL? | Bookings need transactions and row locks, and MySQL's InnoDB has both |
| Why JWT? | The server keeps no login list. Each request proves who is asking |
| How are passwords stored? | As BCrypt hashes, never as plain text |
| Why Swagger? | It shows every endpoint on one page, made from the code, so it stays up to date |
| Can I cancel someone else's booking? | No. The user id comes from the token, and the answer is 404 |
| What would you improve? | Refresh tokens, a time limit to accept a promoted slot, and email messages |

Say only what you can explain. If you do not know something, say so, and say how you would find out.
