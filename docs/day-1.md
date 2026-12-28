# Day 1: an app that starts and talks to MySQL

[Before day 1](before-day-1.md) · [All days](README.md) · [Day 2](day-2.md)

**Goal:** your app starts and MySQL shows five empty tables.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Learn | MySQL from zero: [mysql-basics.md](mysql-basics.md) | 60 min |
| Watch | The Spring Boot video. Type along | 80 min |
| Build | The steps below | 90 min |
| Finish | Run the check and commit | 20 min |

## Watch

- [All SQL Fundamentals Explained in 10 Minutes](https://www.youtube.com/watch?v=3s0lFtUrhSQ) (Learn with Whiteboard, 11 min)
- [What is a Foreign Key Constraint?](https://www.youtube.com/watch?v=5kiMg7GXAsY) (CockroachDB, 4 min)
- [Spring Boot Tutorial for Beginners](https://www.youtube.com/watch?v=gJrjgg1KVL4) (Programming with Mosh, 71 min). It is the most useful video in this guide, so type along with it.

Between the MySQL videos and the Spring Boot one, do the exercises in [mysql-basics.md](mysql-basics.md).

## New ideas

- **Maven** downloads the libraries your project needs. You list them in `pom.xml`.
- **JPA** turns Java objects into table rows and back. **Hibernate** is the library that does this work.
- **A foreign key** is a column that points to a row in another table. Each slot points to its court.

## Code to understand

This is the whole `Court` entity, without its imports. The rest of the entities look the same.

```java
@Entity                                                   // this class matches a table
@Table(name = "courts")                                   // the table is called courts
public class Court {

    @Id                                                   // this is the primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // MySQL picks the number
    private Long id;

    private String name;                                  // matches the column "name"

    protected Court() {                                   // JPA needs an empty constructor
    }

    public Court(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
```

Two more annotations appear in `Slot`:

| Annotation | Meaning |
| --- | --- |
| `@ManyToOne` with `@JoinColumn(name = "court_id")` | Many slots belong to one court. The column `court_id` says which |
| `@Enumerated(EnumType.STRING)` | Save the enum as its name, such as `BOOKED`, not as a number |

A Java name like `startTime` matches the column `start_time` automatically.

## Build

1. In IntelliJ, create a new Java project called `slotrelay`. Choose Maven, JDK 17 and the group `com.slotrelay`. Tick "Create Git repository", then add a `.gitignore` file that contains `target/`, `.idea/` and `.env`.
2. Copy `pom.xml`, `mvnw`, `mvnw.cmd` and the `.mvn` folder from the reference. Then delete two dependencies from your `pom.xml`. `spring-boot-starter-oauth2-resource-server` locks every address as soon as it is there, so it comes back on day 3. `springdoc-openapi-starter-webmvc-ui` makes the Swagger page, so it comes back after day 7.
3. Copy `application.properties` into `src/main/resources`. Change the database name in the URL from `slotrelay` to `my_slotrelay`, so your data stays apart from the reference's.
4. Write `schema.sql` in the same folder, one table at a time. Say what each column is for as you type it.
5. Write `SlotRelayApplication`, the class with `main` that starts everything.
6. Write the entities `Court` and `Slot`, and the enum `SlotStatus` with `AVAILABLE` and `BOOKED`.
7. Write `CourtRepository` and `SlotRepository`. Each is an interface that extends `JpaRepository`, and Spring writes the code behind it.

In IntelliJ, put the cursor on a red class name and press Option+Enter to add its import.

## Check

If you installed MySQL with Homebrew, its root password is empty, so run `export DB_PASSWORD=` first. Then:

```bash
./mvnw spring-boot:run
mysql -u root my_slotrelay -e "SHOW TABLES"   # in a second terminal; add -p if you set a password
```

- [ ] The app prints `Started SlotRelayApplication`
- [ ] MySQL lists `bookings`, `courts`, `slots`, `users` and `waitlist_entries`

**If it fails:** `Access denied` means a wrong password. `Communications link failure` means MySQL is not running. `Port 8080 was already in use` means another app, perhaps the reference, is still running.

## Before you stop

Close the code and answer these aloud:

- What is the difference between a table, a row and a column?
- What does a foreign key stop you from doing?
- What does Spring Boot do for you when the app starts?

Then save your work:

```bash
git add .
git commit -m "Add project setup, tables and first entities"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Before day 1](before-day-1.md) · [All days](README.md) · [Day 2](day-2.md)
