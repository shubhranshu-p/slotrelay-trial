# Interview questions for a Java backend fresher

These are likely questions with answers you can say aloud, written from the interviewer's side. The SlotRelay questions come first, because interviewers often start from your resume. For a deeper explanation of the locking, read [Interview answers](interview.md).

## How to use this

- **Counter** marks the follow-up an interviewer asks to see if you really understand.
- Learn the idea, then say it in your own words. A memorised answer breaks at the first counter question.
- Rebuild the project before you claim it. The answers say "I", so they must be true when you say them.
- If you do not know, say: "I have not used that. My guess is this, and I would check it by doing that."

If you have only one evening, prepare questions 1 to 10, 21, 28, 35, 41, 49 and 59.

## Part 1: SlotRelay

### 1. Tell me about your project.

"SlotRelay is a backend for booking sports courts. Many people can try to book the same court hour at the same moment, and exactly one gets it. The others can join a waitlist. When a booking is cancelled, the first person waiting gets the slot automatically. I used Java 17, Spring Boot, Spring Security with JWT, and MySQL. The most interesting part was stopping double bookings with a row lock, and proving it with JUnit 5 tests that use many threads."

**Counter: What was the hardest part?**
"Understanding that `@Transactional` alone does not stop a double booking. Two transactions can both read the slot as free. I needed a lock on the slot row."

**Counter: Does it have a web page?**
"Yes, a small one in plain HTML, CSS and JavaScript. It only sends requests with the token and shows the answers. All the rules and the locking are in the backend." (Say this only if you added the optional page on day 7.)

### 2. What happens when a user sends a booking request?

1. The request `POST /api/bookings` arrives with a token.
2. Spring Security checks the token's signature and expiry. A bad token gets 401.
3. The controller takes the slot id from the body and the user id from the token.
4. The service starts a transaction and locks the slot row.
5. It checks that the slot has not started and is not booked.
6. It marks the slot BOOKED, saves the booking and commits. The lock opens.
7. The user gets 201 Created.

**Counter: Why not take the user id from the request body?**
"Anyone could write another person's id there. The token is signed, so its id can be trusted."

### 3. How can a double booking happen?

"Booking has two steps: check that the slot is free, then save. If two requests both check before either one saves, both see a free slot and both save. This is called a race condition, because the result depends on timing."

**Counter: Does `@Transactional` fix it?**
"No. A transaction makes my own steps succeed or fail together. It does not stop another transaction from reading the same row in between."

### 4. How did you prevent it?

"I used pessimistic locking. The repository method `findByIdForUpdate` has `@Lock(LockModeType.PESSIMISTIC_WRITE)`, so MySQL runs `SELECT ... FOR UPDATE`. The first transaction gets the row's lock. The second waits, then reads BOOKED and answers 409 Conflict."

**Counter: When is the lock released?**
"When the transaction commits or rolls back. If I throw `ConflictException`, it is a runtime exception, so Spring rolls back and the lock opens."

**Counter: Does this block the whole table?**
"No. I search by primary key, so only that slot's row is locked. People booking other slots do not wait."

### 5. Why pessimistic and not optimistic locking?

"Optimistic locking does not make anyone wait. It keeps a version number on the row, and a save fails if the version has changed. It is good when clashes are rare. For a popular slot, clashes are expected, so I preferred a short wait and one clear answer."

**Counter: What is the cost of your choice?**
"Requests for the same slot stand in a queue, and each one holds a database connection while it waits. So the transaction must be short. I would never call a slow service, such as email or payment, while holding the lock."

**Counter: Would optimistic locking also be correct?**
"Yes. Both prevent the double booking. With optimistic locking I would add a `@Version` field and turn the version error into a 409."

### 6. Why not use `synchronized` in Java?

"It works inside one running copy of the app only. With two servers, each has its own lock, and both could book the slot. The database is shared by all servers, so the lock belongs there."

**Counter: With one server, is `synchronized` on the `@Transactional` method enough?**
"No. Spring starts and commits the transaction outside my method. The Java lock would open just before the commit, so another thread could still read old data."

### 7. Why did you use READ_COMMITTED?

"MySQL's default is REPEATABLE READ. There, a transaction keeps seeing the data as it was at its first normal read. In `cancel`, I read the slot id first and then wait for the lock. With the default, a second cancel request would still see the old CONFIRMED booking after waiting. It could then promote a second person. READ_COMMITTED gives each query the newest committed data."

**Counter: What did you give up?**
"Reading the same row twice in one transaction may give different results. That is safe here, because the slot lock protects every change to that slot."

### 8. How does the waitlist stay first in, first out?

"Joining takes the same slot lock, so people join one at a time. The auto increment id then records the order. The next person is the WAITING entry with the smallest id for that slot."

**Counter: Why not sort by time?**
"Two entries can have the same timestamp. Ids are never equal."

**Counter: Why not use a Java `Queue`?**
"It lives in memory. It would be lost on a restart, and two servers would have two different queues."

### 9. What happens when someone cancels?

"In one transaction I lock the slot, mark the booking CANCELLED, and look for the first person waiting. If there is one, they get a new booking and the slot stays BOOKED. If nobody waits, the slot becomes AVAILABLE. Nobody can take the slot in between."

**Counter: What if the server crashes halfway?**
"The transaction was not committed, so the database undoes everything. The old booking stays."

**Counter: What if the user sends cancel twice?**
"The second request waits for the lock, then sees CANCELLED and gets 409. I have a test for this, and only one person is promoted."

### 10. How did you test concurrency?

"I create 50 users and 50 threads. All threads wait at a `CountDownLatch`, like a starting gate, and then try to book the same slot. I check that exactly one succeeds and the database has one CONFIRMED booking. The other 49 must fail with `ConflictException`."

**Counter: How do you know the test is useful?**
"When I remove the `@Lock` line, the test fails. When I put it back, it passes."

**Counter: Do all 50 really hit the database together?**
"Not all. Spring Boot's connection pool has 10 connections by default, so at most 10 are inside MySQL at once. The test is strong evidence, but the lock is the real reason it is correct."

### 11. Can your code have a deadlock?

"A deadlock needs two transactions that each hold a lock the other one wants. Each of my operations locks only one slot, and always locks it first, so the risk is very low. If I booked two slots together, I would always lock the smaller id first."

**Counter: What does MySQL do in a deadlock?**
"InnoDB detects it, rolls back one transaction and lets the other continue. The app can retry the one that failed."

### 12. Could you prevent double bookings without a lock on the slot?

"Yes, in two ways. One is a single update: `UPDATE slots SET status='BOOKED' WHERE id=? AND status='AVAILABLE'`. If it changes one row, I won. If it changes zero rows, someone else did. The other way is a unique rule in the database."

**Counter: Would `UNIQUE(slot_id)` on bookings work?**
"Not in my design. I keep cancelled bookings as history, so one slot can have many booking rows. I would need a unique rule that counts only confirmed bookings."

### 13. Explain your tables.

"There are five. `users` holds people. `courts` holds courts. `slots` has one row for each court and hour. `bookings` links a user to a slot, and `waitlist_entries` links a waiting user to a slot. Slots have a unique rule on court and start time, so the same hour cannot exist twice."

**Counter: Why store the status in `slots` if `bookings` already tells you?**
"It makes availability quick to read, and it gives me one row to lock. The cost is that the two must always agree, so I change both in one transaction."

### 14. What are the weak points of your project?

Pick two or three and say how you would fix each.

- "A promoted person gets no message. I would add an email, sent after the commit."
- "The promoted person is booked without being asked. I would give them a time limit to accept."
- "A token cannot be cancelled before its 60 minutes end. I would use shorter tokens plus refresh tokens."
- "If two admins create the same court at the same moment, the unique rule stops the second, but that admin sees a 500 error. I would turn it into a 409, as I already do for duplicate emails."
- "Times are saved without a time zone. That is fine for one city, not for many."

**Counter: Why did you not fix them already?**
"I kept the scope small so that the main problem, safe booking under load, was finished and tested first."

### 15. Did you use AI or a tutorial?

Tell the truth. For example: "Yes. I studied a reference version made with AI, then rebuilt it myself to learn it. I can explain any line, and we can open any file you like."

**Counter: Then change something now. Let each user hold at most two bookings.**
"I would count the user's CONFIRMED bookings for slots that have not started, and return 409 if there are already two. But two requests for different slots could both count one. So I would also lock the user's row first, in every place that gives someone a booking, including the waitlist promotion."

## Part 2: Java basics

### 16. What are the four ideas of object oriented programming?

- **Encapsulation:** keep data private and change it through methods.
- **Inheritance:** a class reuses another class with `extends`.
- **Polymorphism:** one call behaves differently for different objects.
- **Abstraction:** show what something does and hide how.

**Counter: Show one from your project.**
"`BookingService` calls `SlotRepository`, which is an interface. The service knows what it does, not how. That is abstraction."

### 17. What is the difference between overloading and overriding?

"Overloading is the same method name with different parameters, chosen at compile time. Overriding is a child class replacing a parent's method with the same parameters, chosen at run time."

**Counter: Can you override a static method?**
"No. A static method belongs to the class. A child can declare the same one, but that is called hiding."

### 18. When do you use an interface and when an abstract class?

"An interface says what a class can do, and a class can implement many. An abstract class shares common code and fields, and a class can extend only one."

**Counter: Can an interface have method bodies?**
"Yes, since Java 8 with `default` and `static` methods. But it cannot hold fields that change for each object."

### 19. What is the difference between `==` and `equals`?

"For objects, `==` checks if both are the same object. `equals` checks if they mean the same thing, if the class defines it. For strings I use `equals`."

**Counter: Why does `"a" == "a"` give true?**
"Java keeps one copy of equal string literals in the string pool. With `new String("a")` it would be false."

### 20. Why is `String` immutable?

"It cannot change after it is created. This makes it safe to share between threads, to keep in the string pool and to use as a map key."

**Counter: What do you use to build a long string in a loop?**
"`StringBuilder`, because `+` in a loop creates many temporary strings."

### 21. How does a `HashMap` work?

"It has an array of buckets. It uses the key's `hashCode` to choose a bucket, then `equals` to find the exact key. With good hash codes, `get` and `put` take about constant time."

**Counter: What if two keys land in the same bucket?**
"That is a collision. They are kept in a linked list. Since Java 8, a long list can turn into a tree, so the worst case is O(log n) and not O(n)."

**Counter: When does it grow?**
"When it is 75 percent full by default. It doubles the array and spreads the entries again."

### 22. Why must you override `hashCode` when you override `equals`?

"Equal objects must have equal hash codes. If they do not, a `HashMap` may look in the wrong bucket and not find the key."

**Counter: May two different objects have the same hash code?**
"Yes. That is only a collision, and `equals` decides."

### 23. What is the difference between `ArrayList` and `LinkedList`?

"`ArrayList` uses an array, so getting item number 500 is fast. `LinkedList` uses connected nodes, so it must walk there. I use `ArrayList` almost always."

**Counter: Is inserting in the middle faster in a `LinkedList`?**
"Only if I already stand at that place. Finding the place still takes O(n)."

### 24. What are checked and unchecked exceptions?

"Checked exceptions, such as `IOException`, must be caught or declared. Unchecked ones extend `RuntimeException` and need neither. My `ConflictException` and `NotFoundException` are unchecked."

**Counter: Why does this matter in Spring?**
"By default `@Transactional` rolls back for unchecked exceptions but not for checked ones."

### 25. What are streams? Give an example.

"A stream processes a collection step by step, without changing it. In my project, `courts.findAll().stream().map(CourtResponse::from).toList()` turns entities into responses."

**Counter: What is the difference between `map` and `filter`?**
"`map` changes each item. `filter` keeps only the items that pass a test."

### 26. What is `Optional`?

"A box that holds a value or nothing. It reminds me to handle the empty case. I use `findByIdForUpdate(id).orElseThrow(...)` to return a 404 when the slot does not exist."

**Counter: What is wrong with calling `get()` directly?**
"It throws an exception if the box is empty, so I have the same problem as with null."

### 27. Which newer Java features did you use?

"Records. My request and response classes are records, which are short classes for data that does not change. Java writes the constructor, the accessors, `equals` and `hashCode`. Java 17 also has text blocks, switch expressions and sealed classes."

**Counter: Why are your entities not records?**
"JPA needs a constructor without arguments and fields it can change. Records have final fields."

## Part 3: Threads and memory

### 28. What is a race condition?

"Two threads use the same data and the result depends on who is first. `count++` is an example. It is three steps: read, add, write. Two threads can read the same value, and one addition is lost."

**Counter: How do you fix `count++`?**
"With `AtomicInteger`, or a `synchronized` block."

### 29. What is the difference between `synchronized` and `volatile`?

"`synchronized` lets one thread in at a time and also makes changes visible to the others. `volatile` only makes changes visible. It does not make `count++` safe."

### 30. Why use a thread pool?

"Creating a thread costs time and memory. A pool reuses threads and limits how many run. My concurrency test uses `Executors.newFixedThreadPool`."

**Counter: What is the difference between `Runnable` and `Callable`?**
"`Callable` returns a result and may throw a checked exception. `Runnable` does neither. My test uses `Callable` because I need the booking back."

### 31. What is the difference between `HashMap` and `ConcurrentHashMap`?

"`HashMap` is not safe when several threads change it. `ConcurrentHashMap` is, and it does not lock the whole map for each change."

**Counter: Could you use it to prevent double bookings?**
"Only with one server, and it forgets everything on a restart. The database is the right place."

### 32. What are the stack and the heap?

"Each thread has its own stack, with its method calls and local variables. The heap is shared and holds the objects. The garbage collector frees objects that nothing can reach any more."

**Counter: Can Java still have a memory leak?**
"Yes. If a static list keeps growing, its objects are still reachable, so they are never freed."

## Part 4: Spring Boot

### 33. What is the difference between Spring and Spring Boot?

"Spring is the framework that creates and connects objects. Spring Boot sets it up for me, with sensible defaults, starter dependencies and a built-in web server."

**Counter: What does `@SpringBootApplication` do?**
"It combines three things: this is a configuration class, turn on auto configuration, and scan this package for components."

### 34. What is dependency injection?

"A class does not create what it needs. Spring passes it in. `BookingService` receives its repositories in the constructor."

**Counter: Why the constructor and not `@Autowired` on fields?**
"The fields can be final, nothing can be forgotten, and in a test I can pass my own objects."

### 35. How does `@Transactional` work?

"Spring puts a wrapper, called a proxy, around my class. The proxy starts a transaction, calls my method, and then commits. If a runtime exception comes out, it rolls back."

**Counter: When does it silently not work?**
"When a method calls another method of the same class. That call does not go through the proxy, so the annotation on the second method is ignored."

### 36. What is a bean, and what is its default scope?

"A bean is an object that Spring creates and manages. The default scope is singleton, which means one object for the whole app."

**Counter: So many requests share one `BookingService`. Is that safe?**
"Yes, because it keeps no data about a request in its fields. Each request uses its own local variables."

### 37. Why do you have controller, service and repository layers?

"Each has one job. The controller handles HTTP, the service holds the rules, and the repository talks to the database. I can test or change one without touching the others."

**Counter: What is the difference between `@Component`, `@Service` and `@Repository`?**
"All three create beans. `@Service` shows the purpose. `@Repository` also turns database errors into Spring's own exceptions."

### 38. Why use DTOs and not return entities?

"The entity matches the table, and the DTO matches the JSON. If I returned the `User` entity, I could leak the password hash. I can also change a table without breaking the API."

### 39. How do you handle errors?

"The service throws `NotFoundException` or `ConflictException`. One class with `@RestControllerAdvice` turns them into 404 and 409 answers in JSON. The controllers need no try and catch."

**Counter: How do you check input?**
"With `@Valid` and rules such as `@NotBlank` and `@Email` on the request record. Bad input gets 400."

### 40. How do you keep passwords and secrets out of the code?

"The properties file reads environment variables, for example `${JWT_SECRET:...}`. The value after the colon is a default for my own computer. On a real server I set a real secret."

**Counter: What is the danger of that default?**
"If I forget to set the variable, the app starts with a secret that is known. A safer version would refuse to start."

## Part 5: Security and REST

### 41. What is a JWT?

"A signed text token with three parts: header, payload and signature. Mine holds the user id, the role, and the issue and expiry times. The server checks the signature with its secret, so it does not need to store sessions."

**Counter: Can I read what is inside?**
"Yes. It is encoded, not encrypted, so I never put a password in it. You can read it, but you cannot change it without breaking the signature."

**Counter: How do you log someone out?**
"The client deletes the token. The token itself works until it expires, 60 minutes in my project. To stop it earlier, I need a list of blocked tokens or short tokens with refresh tokens."

### 42. What is the difference between authentication and authorization?

"Authentication asks who you are. Authorization asks what you may do. A missing or bad token gives 401. A normal user trying to create a court gets 403."

**Counter: What if Ravi cancels Asha's booking?**
"He gets 404. I search by booking id and user id together. It does not even tell him that the booking exists."

### 43. How do you store passwords?

"As BCrypt hashes. A hash cannot be turned back into the password. At login I hash what the user typed and compare."

**Counter: Why not SHA-256?**
"It is too fast, so an attacker can try billions of guesses. BCrypt is slow on purpose and adds a random salt, so equal passwords get different hashes."

### 44. Why did you turn off CSRF protection?

"CSRF tricks a browser into sending its cookies to my server. I do not use cookies for login. The token is in the `Authorization` header, which a browser does not add by itself."

**Counter: When must you turn it on?**
"If I keep the login in a cookie."

### 45. How do you prevent SQL injection?

"Values are sent separately from the SQL, as parameters. Spring Data does this in my repository methods. I never join user text into a query."

### 46. What makes an API RESTful?

"URLs name things, and HTTP methods say what to do with them. `POST /api/bookings` creates, `GET` reads, and `DELETE /api/bookings/5` cancels. Each request carries all it needs."

**Counter: What is the difference between PUT and PATCH?**
"PUT replaces the whole thing. PATCH changes a part."

### 47. What does idempotent mean?

"Doing it twice leaves the server in the same state as doing it once. GET, PUT and DELETE should be idempotent. POST usually is not."

**Counter: Your second DELETE returns 409. Is it still idempotent?**
"Yes. The answer is different, but the state is the same: the booking is cancelled once."

### 48. Which status codes do you use?

- **200, 201 and 204:** success, created, and success with no body
- **400:** the request is badly formed
- **401 and 403:** not logged in, and not allowed
- **404:** not found
- **409:** the request is fine, but the current state does not allow it
- **500:** a mistake on the server

**Counter: Why 409 and not 400 for a booked slot?**
"The request itself is correct. A minute earlier it would have worked."

## Part 6: MySQL and JPA

### 49. What does ACID mean?

- **Atomic:** all steps happen, or none.
- **Consistent:** the database rules stay true.
- **Isolated:** transactions running together do not disturb each other. How strictly depends on the isolation level.
- **Durable:** after a commit, the data survives a crash.

**Counter: Show atomic in your project.**
"Cancelling and promoting the next person. If the promotion fails, the cancellation is undone too."

### 50. What are the isolation levels?

From weakest to strongest:

- **READ UNCOMMITTED:** may see changes that are not saved yet.
- **READ COMMITTED:** sees only saved changes, newest each time.
- **REPEATABLE READ:** keeps seeing the same data. This is MySQL's default.
- **SERIALIZABLE:** behaves as if transactions ran one by one. It is the slowest.

**Counter: Why not SERIALIZABLE everywhere?**
"More waiting and more deadlocks. I lock the one row I need instead."

### 51. What is an index?

"Like the index of a book. MySQL finds rows without reading the whole table. InnoDB uses a B+ tree, which also keeps values in order."

**Counter: Why not index every column?**
"Every insert and update must also change the indexes, and they take space."

**Counter: Explain your index on `(slot_id, status, id)`.**
"It fits the question 'who is first in line for this slot?' MySQL goes to the slot, then to WAITING, and the first id there is the answer."

### 52. What is the difference between INNER JOIN and LEFT JOIN?

"INNER JOIN returns only rows that match in both tables. LEFT JOIN returns every row from the left table, with NULL where nothing matches."

**Counter: Find courts that have no slots.**

```sql
SELECT c.name
FROM courts c
LEFT JOIN slots s ON s.court_id = c.id
WHERE s.id IS NULL;
```

### 53. What is the difference between WHERE and HAVING?

"WHERE filters rows before grouping. HAVING filters groups after grouping."

**Counter: Find users with more than three confirmed bookings.**

```sql
SELECT user_id, COUNT(*) AS total
FROM bookings
WHERE status = 'CONFIRMED'
GROUP BY user_id
HAVING COUNT(*) > 3;
```

### 54. Find the second highest salary.

```sql
SELECT MAX(salary)
FROM employees
WHERE salary < (SELECT MAX(salary) FROM employees);
```

**Counter: What if everyone earns the same?**
"It returns NULL, because there is no second salary."

### 55. What is the difference between JPA, Hibernate and Spring Data JPA?

"JPA is the standard, only rules. Hibernate does the work. Spring Data JPA sits on top and writes the repository code from my method names."

### 56. What is the N+1 problem?

"I load 10 bookings with one query, and then each booking runs another query for its slot. That is 11 queries. I use `join fetch` in `findAllForUser` to load everything in one."

**Counter: Is there any N+1 left in your project?**
"Yes, a small one. Listing my waitlist places runs one count query for each entry. A person has few entries, so it is fine now. One combined query would fix it."

### 57. What is normalization?

"Storing each fact once. A booking stores the user's id, not the name and email, so a changed email is changed in one place."

**Counter: When would you break this rule?**
"When reading must be very fast and I accept keeping copies in step. The status in my `slots` table is a small example."

### 58. Why MySQL and not MongoDB?

"Users, slots and bookings are clearly connected, and I need transactions and row locks. MySQL fits that directly. MongoDB is useful when the shape of the data changes a lot."

**Counter: Does MongoDB have transactions?**
"Yes, newer versions do. For this data I still prefer tables with foreign keys and unique rules."

## Part 7: System design

For a fresher, the interviewer mostly wants clear thinking. Use these steps: ask questions, list the features, draw the parts, design the tables, find the slow or risky part, and say what you give up.

### 59. How would you grow SlotRelay to a million users?

1. "First I would measure, to find what is really slow."
2. "I would run several copies of the app behind a load balancer. This is easy because the app keeps no sessions, and the lock is in the database."
3. "People look at availability far more often than they book. I would serve those reads from a cache such as Redis, or from read replicas."
4. "Bookings would still go to the main database and take the lock."
5. "Emails would go through a queue, so that a booking does not wait for them."

**Counter: The cache says a slot is free, but it was just booked. Is that a problem?**
"No. The cache is only for showing. The booking checks the real row under the lock, so the user gets a 409 and a fresh list."

**Counter: Ten thousand people want one slot at 9:00. What breaks?**
"The waiting requests use up the database connections, so other bookings suffer. I would set a short lock timeout, limit requests per user, and refuse quickly if the slot is already booked. For very big events I would put requests in a queue."

**Counter: One database is not enough for the writes. What now?**
"I would split the data by court or city. Each booking touches one slot, so it stays inside one database."

### 60. How would you add payment?

"I would not hold the database lock while the user pays, because that can take minutes. I would add a HELD status with an end time. The steps are: lock and hold the slot for 10 minutes, release the lock, take the payment, then lock again and confirm. A job frees holds that have ended."

**Counter: The payment succeeds, but the hold has just ended. What do you do?**
"If the slot is still free, I confirm it. If someone else has it, I refund the money automatically."

**Counter: The user presses Pay twice.**
"I send a unique key with each payment, called an idempotency key. The payment service sees the same key and charges once."

### 61. How would you tell a promoted person?

"After the commit, not inside the transaction. In the same transaction as the promotion, I save a row in a `notifications` table. A background job reads it, sends the email and marks it as sent."

**Counter: Why not just send the email after saving?**
"If the app crashes between the commit and the email, the message is lost. The saved row survives. This is called the outbox pattern."

**Counter: Can the person get two emails?**
"Yes, if the job crashes after sending but before marking. One extra email is better than none."

### 62. Design a URL shortener.

- **Features:** make a short link, and redirect to the long one.
- **API:** `POST /links` creates one, and `GET /{code}` answers with a redirect.
- **Table:** `code` as the primary key, `long_url` and `created_at`.
- **Code:** take a unique number and write it with 62 characters (a to z, A to Z, 0 to 9). Seven characters give about 3.5 trillion codes.
- **Speed:** links are read far more than they are made, so keep popular ones in a cache.

**Counter: 301 or 302 redirect?**
"301 is permanent and browsers may remember it, so it is faster but I miss some clicks. 302 comes to my server each time, so I can count."

**Counter: Can people guess other links?**
"Yes, if the numbers go up by one. I would use random codes and try again if a code already exists."

### 63. How would you limit how many requests a user can send?

"I count requests for each user and minute, and answer 429 when there are too many. With several servers, the count must be in a shared place such as Redis."

**Counter: What is wrong with counting by the minute?**
"A user can send a full amount at the end of one minute and again at the start of the next. A token bucket is smoother. Tokens fill at a steady speed, and each request uses one."

### 64. Monolith or microservices for SlotRelay?

"A monolith, which means one app. Booking, cancelling and the waitlist must change together in one transaction. Splitting them would make that much harder. I might separate notifications first, because they can happen later."

## Part 8: Testing and tools

### 65. What is the difference between a unit test and an integration test?

"A unit test checks one class alone and is fast. An integration test checks parts working together. My tests are integration tests. They start the app and use a real MySQL, because the row lock lives in the database."

**Counter: Why not use H2, the in-memory database?**
"Its locking is not the same as MySQL's, so a passing test would not prove much."

**Counter: What is a mock?**
"A fake object that gives answers I choose. It is useful for an email service, but it cannot test a real lock."

### 66. Which JUnit 5 annotations do you know?

"`@Test` marks a test. `@BeforeEach` runs before every test, and I use it to empty the database. `@AfterEach` runs after. `@ParameterizedTest` runs one test with many inputs."

**Counter: Why empty the database each time?**
"So that no test depends on another, and they can run in any order."

### 67. A request is slow in production. What do you do?

1. "Check if one request is slow or all of them, and what changed recently."
2. "Look at the logs and times to find the slow part."
3. "If it is a query, run `EXPLAIN` to see if it uses an index."
4. "Check whether requests are waiting for locks or for a free database connection."
5. "Fix one thing and measure again."

### 68. What is the difference between git merge and git rebase?

"Merge joins two branches and keeps the history as it happened. Rebase moves my commits on top of the other branch, so the history is a straight line."

**Counter: When should you not rebase?**
"On commits that other people already use, because it rewrites them."

## Part 9: Small coding tasks

Say your idea aloud before you type. Then say how much time and memory it needs.

### 69. Find the first character that does not repeat.

```java
static Character firstUnique(String text) {
    Map<Character, Integer> counts = new LinkedHashMap<>();
    for (char c : text.toCharArray()) {
        counts.merge(c, 1, Integer::sum);
    }
    for (Map.Entry<Character, Integer> entry : counts.entrySet()) {
        if (entry.getValue() == 1) {
            return entry.getKey();
        }
    }
    return null;
}
```

"I count each character, then take the first one with a count of 1. The time is O(n)."

**Counter: Why `LinkedHashMap`?**
"It remembers the order in which I added the keys. `HashMap` does not."

### 70. Find two numbers that add up to a target.

```java
static int[] twoSum(int[] numbers, int target) {
    Map<Integer, Integer> seen = new HashMap<>();
    for (int i = 0; i < numbers.length; i++) {
        Integer other = seen.get(target - numbers[i]);
        if (other != null) {
            return new int[] {other, i};
        }
        seen.put(numbers[i], i);
    }
    return new int[0];
}
```

"For each number I ask whether I have already seen the one it needs. The time is O(n), and so is the memory."

**Counter: Can you do it without extra memory?**
"With two loops, but that takes O(n²). If the array is sorted, I can walk from both ends in O(n)."

### 71. Check if two bookings overlap.

```java
static boolean overlaps(LocalDateTime startA, LocalDateTime endA,
                        LocalDateTime startB, LocalDateTime endB) {
    return startA.isBefore(endB) && startB.isBefore(endA);
}
```

**Counter: One ends at 7:00 and the next starts at 7:00. Do they overlap?**
"No. `isBefore` is strict, so touching times are fine."

**Counter: Why does SlotRelay not need this check?**
"Its slots are fixed one hour rows. The unique rule on court and start time is enough."

### 72. Build a small cache that removes the least recently used item.

```java
class LruCache<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;

    LruCache(int capacity) {
        super(16, 0.75f, true); // true means: order by last use
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }
}
```

**Counter: How would you build it without `LinkedHashMap`?**
"A `HashMap` to find an item quickly, plus a doubly linked list to keep the order. Both reading and adding take O(1)."

## Part 10: About you

Use your own true stories here. These are shapes, not lines to copy.

### 73. Tell me about yourself.

Say it in under a minute: who you are and what you study, what you like about backend work, one line about SlotRelay, and why this job interests you.

### 74. Tell me about a hard bug.

Use four steps: what happened, what you tried, what the cause was, and what you learned. While you rebuild the project, write down one real bug each day. You will then have true stories.

### 75. Why should we hire you?

"I may not know everything yet, but I learn quickly and I check my work. In SlotRelay I did not stop when it worked for one user. I tested it with 50 at the same time." Say this only after you have done it.

### 76. What is your weakness?

Choose a real one and say what you do about it. For example: "I have not worked on a large codebase yet. I practise by reading other people's code and small changes to open projects." Use it only if it is true for you.

### 77. Do you have questions for us?

- "What would I work on in my first three months?"
- "How do you review code and help new developers?"
- "How do you test and release changes?"
