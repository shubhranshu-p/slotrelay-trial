# When you are stuck

[All days](README.md)

## What to do, in this order

1. **Read the first line of the error, then the last `Caused by:` line.** The last one is usually the real reason.
2. **Look in the table below.**
3. **Check what you changed last.** Undo it. If the app works again, the problem is in that change.
4. **Compare one file with the reference.** Look for a missing annotation first.
5. **After 30 minutes, take the answer.** Read the reference file, understand it, close it and type it from memory.
6. **Write down what was wrong.** "The hardest bug I had" is a common interview question.

## Common errors

| What you see | What it means | What to do |
| --- | --- | --- |
| `Access denied for user 'root'` | Wrong MySQL password | Set `DB_PASSWORD` in the same terminal that starts the app. Homebrew's password is empty: `export DB_PASSWORD=` |
| `Communications link failure` | MySQL is not running | `brew services start mysql` |
| `Port 8080 was already in use` | Another app is running, often the reference | Stop it with Ctrl+C. To find it: `lsof -i :8080` |
| `permission denied: ./mvnw` | The file may not be run yet | `chmod +x mvnw` |
| `release version 17 not supported` | Maven is using an older Java | Run `java -version` and install JDK 17 |
| `Schema-validation: missing table` or `missing column` | An entity and `schema.sql` do not match | Compare the names. Java `startTime` is `start_time` in SQL |
| You changed `schema.sql` and nothing happened | `CREATE TABLE IF NOT EXISTS` skips tables that exist | `DROP DATABASE my_slotrelay;` and start again. This deletes your practice data |
| `required a bean of type ... that could not be found` | Spring does not know the class | Add `@Service` or `@Component`, or check that the class is inside `com.slotrelay` |
| `LazyInitializationException` | You read a linked object after the transaction ended | Load it with `join fetch`, as `BookingRepository` does |
| 401 on every request | The token is missing, wrong or older than 60 minutes | Log in again. The header is `Authorization: Bearer <token>`, with one space |
| 401 on the Swagger page itself | Spring Security blocks the page | Add the `/swagger-ui` and `/v3/api-docs` line to `SecurityConfig`, above `anyRequest()` |
| 401 inside the Swagger page | You have not given it the token | Press **Authorize** and paste the token without the word `Bearer` |
| 403 | You are logged in, but not as an admin | Log in as the admin to add courts or slots |
| 400 | The JSON is wrong or a field is missing | Read `detail` in the answer. Check quotes and commas |
| 404 on your own address | The path does not match | Compare it with `@RequestMapping` and `@GetMapping` |
| A request hangs, or `Lock wait timeout exceeded` | Someone else holds the row lock | You probably left a MySQL terminal open after `FOR UPDATE`. Type `COMMIT;` there |

## If you fall behind

Keep the order and cut the extras. Never skip day 4, because it is the heart of the project.

- **Must have:** days 1 to 5, and the test with 50 bookings from day 6.
- **Can wait:** `ApiFlowTest`, the other two concurrency tests, the admin addresses and the web page.
- **Copy without shame:** `schema.sql`, `pom.xml`, `DataSeeder` and `GlobalExceptionHandler`. Read them line by line, but spend your typing time on the services.
