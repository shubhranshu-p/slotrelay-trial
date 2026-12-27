# Day 2: courts and free slots over the web

[Day 1](day-1.md) · [All days](README.md) · [Day 3](day-3.md)

**Goal:** open a web address and see which hours of a court are free.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Watch | Two videos | 35 min |
| Read | New ideas, and the code to understand | 25 min |
| Build | The steps below | 2 h 30 min |
| Finish | Run the check and commit | 30 min |

## Watch

- [Spring Boot CRUD Tutorial](https://www.youtube.com/watch?v=7nonQ2dYgiE) (CodeSnippet by Chetan, 23 min)
- [Postman API Testing Tutorial](https://www.youtube.com/watch?v=CLG0ha_a0q8) (Code Bless You, 8 min)

## New ideas

- **GET** reads something. **POST** creates something. **DELETE** removes or cancels something.
- **A status code** is the short answer to a request: 200 fine, 201 created, 400 bad request, 404 not found, 409 not allowed right now.
- **JSON** is the text format for data, such as `{"name": "Court A"}`.
- **Why not return the entity?** A DTO shows only what you choose. Returning a `User` entity, for example, would leak the password hash.

## Code to understand

```java
@RestController                          // answers web requests with JSON
@RequestMapping("/api/courts")           // every address here starts with this
public class CourtController {

    private final CourtService courtService;

    public CourtController(CourtService courtService) {   // Spring passes the service in
        this.courtService = courtService;
    }

    @GetMapping("/{courtId}/slots")      // GET /api/courts/1/slots?date=2030-01-01
    public List<SlotResponse> listSlots(@PathVariable Long courtId,        // the 1
                                        @RequestParam LocalDate date) {    // the date
        return courtService.listSlots(courtId, date);
    }

    @PostMapping                         // POST /api/courts
    @ResponseStatus(HttpStatus.CREATED)  // answer 201 instead of 200
    public CourtResponse createCourt(@Valid @RequestBody CourtRequest request) {
        return courtService.createCourt(request.name());
    }
}
```

`@RequestBody` turns the JSON that was sent into a Java object. `@Valid` checks its rules, such as `@NotBlank`, before your method runs.

## Build

1. Write the DTOs `CourtRequest`, `CourtResponse`, `CreateSlotsRequest` and `SlotResponse`. Java records suit these, because they only carry data.
2. Write `NotFoundException` and `ConflictException`. Then write `GlobalExceptionHandler`, which turns them into 404 and 409 answers. Leave out its `BadCredentialsException` part until day 3.
3. Write `CourtService` with `listCourts`, `listSlots`, `createCourt` and `createSlots`. A day has 16 slots of one hour, from 06:00 to 22:00.
4. Write `CourtController` with the four court addresses.
5. Write `DataSeeder`, which adds two courts and seven days of slots on the first start. Leave out the admin user until day 3.

## Check

Set `DATE` to tomorrow. The app creates slots for the next seven days only.

```bash
DATE=2026-12-28
curl localhost:8080/api/courts
curl "localhost:8080/api/courts/1/slots?date=$DATE"
curl -i "localhost:8080/api/courts/99/slots?date=$DATE"
```

- [ ] The first call lists Court A and Court B
- [ ] The second lists 16 slots, all `AVAILABLE`
- [ ] The third answers 404 with "Court not found"
- [ ] A POST to `/api/courts` with an empty name answers 400

## Before you stop

Close the code and answer these aloud:

- Which class receives the request, which holds the rules and which talks to MySQL?
- Why does the API return `CourtResponse` and not `Court`?
- When do you answer 404, and when 409?

Then save your work:

```bash
git add .
git commit -m "Add courts and availability API"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 1](day-1.md) · [All days](README.md) · [Day 3](day-3.md)
