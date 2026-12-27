# MySQL from zero

[All days](README.md) · [Day 1](day-1.md)

MySQL is a program that stores data in tables. You talk to it in a language called SQL. SlotRelay needs only the few commands on this page. It takes about 45 minutes if you type every command yourself.

## The words

| Word | Meaning | In Java terms |
| --- | --- | --- |
| Database | A folder for tables | A package |
| Table | A list of things of one kind | A class |
| Column | One property, with a type | A field |
| Row | One thing in the table | An object |
| Primary key | The number that identifies a row, usually `id` | A unique reference |
| Foreign key | A column that holds the id of a row in another table | A field that points to another object |

## Open MySQL

```bash
mysql -u root      # add -p if you set a password
```

Every SQL command ends with a semicolon. If you see `->`, MySQL is waiting for the rest of your command, so type `;` and press Enter.

## 1. Create a database and two tables

```sql
CREATE DATABASE practice;
USE practice;
CREATE TABLE courts (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE slots (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    court_id   BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    status     ENUM('AVAILABLE', 'BOOKED') NOT NULL,
    FOREIGN KEY (court_id) REFERENCES courts (id)
);
```

| SQL | Meaning |
| --- | --- |
| `BIGINT` | A whole number, like `long` |
| `VARCHAR(100)` | Text of up to 100 characters |
| `DATETIME` | A date and a time |
| `ENUM(...)` | Only one of the listed values |
| `AUTO_INCREMENT` | MySQL fills in the next number |
| `NOT NULL` | Must have a value |
| `UNIQUE` | No two rows may have the same value |

## 2. Add rows

```sql
INSERT INTO courts (name) VALUES ('Court A'), ('Court B');

INSERT INTO slots (court_id, start_time, status) VALUES
    (1, '2030-01-01 06:00:00', 'AVAILABLE'),
    (1, '2030-01-01 07:00:00', 'AVAILABLE'),
    (2, '2030-01-01 06:00:00', 'BOOKED');
```

You did not give an `id`. MySQL chose 1, 2 and 3.

## 3. Read rows

```sql
SELECT * FROM slots;
SELECT id, start_time FROM slots WHERE status = 'AVAILABLE' ORDER BY start_time;
SELECT COUNT(*) FROM slots WHERE court_id = 1;
```

The second command shows two slots, and the third answers 2.

## 4. Change a row

```sql
UPDATE slots SET status = 'BOOKED' WHERE id = 1;
```

Never forget the `WHERE`. Without it, every row changes.

## 5. Read two tables together

```sql
SELECT slots.id, courts.name, slots.status
FROM slots
JOIN courts ON slots.court_id = courts.id;
```

`JOIN` puts each slot next to the court that it points to.

## 6. Let MySQL protect you

Both of these fail, and that is the point:

```sql
INSERT INTO courts (name) VALUES ('Court A');
INSERT INTO slots (court_id, start_time, status) VALUES (99, '2030-01-01 06:00:00', 'AVAILABLE');
```

The first says `Duplicate entry`, because names are `UNIQUE`. The second says `a foreign key constraint fails`, because court 99 does not exist.

## 7. Undo with a transaction

```sql
START TRANSACTION;
UPDATE slots SET status = 'BOOKED' WHERE id = 2;
SELECT status FROM slots WHERE id = 2;
ROLLBACK;
SELECT status FROM slots WHERE id = 2;
```

The first answer is `BOOKED` and the second is `AVAILABLE`. `ROLLBACK` undid the change. `COMMIT` would have kept it. Day 4 is built on this idea.

## 8. Clean up

```sql
DROP DATABASE practice;
exit
```

`DROP` deletes for good, so read the name twice before you press Enter.

## Quick exercise

Do steps 1 and 2 again, then write these yourself:

1. Show only the slots of Court B.
2. Mark slot 2 as `BOOKED`.
3. Count how many slots are `BOOKED`.

<details>
<summary>Answers</summary>

```sql
SELECT * FROM slots WHERE court_id = 2;
UPDATE slots SET status = 'BOOKED' WHERE id = 2;
SELECT COUNT(*) FROM slots WHERE status = 'BOOKED';
```

Right after steps 1 and 2, the count is 2.

</details>
