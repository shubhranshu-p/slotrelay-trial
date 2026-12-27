# Day 4: booking and cancelling, with the row lock

[Day 3](day-3.md) · [All days](README.md) · [Day 5](day-5.md)

**Goal:** when many people book the same slot at once, exactly one gets it. This is the most important day, so go slowly.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Watch | Three videos | 60 min |
| Read | New ideas. Draw the race condition on paper | 30 min |
| Build | The steps below | 2 h |
| Finish | Run the check, watch the lock and commit | 45 min |

## Watch

- [Race Condition in Java](https://www.youtube.com/watch?v=7eV4nib3Cm8) (Telusko, 13 min)
- [ACID Properties in Databases](https://www.youtube.com/watch?v=GAe5oB742dw) (ByteByteGo, 5 min)
- [Optimistic and Pessimistic Locking with a Movie Seat Booking Example](https://www.youtube.com/watch?v=lR6y-0RC5cc) (Java Techie, 41 min), which is very close to this project

## New ideas

- **A race condition** is a bug that depends on timing. Two people see the last free seat, and both take it.
- **A row lock** is like the key to a changing room. One person holds it, and the next waits at the door until it comes back.
- **Commit** means "save everything I did in this transaction". The lock is given back at that moment.

## Build

1. Write `Booking`, `BookingStatus`, `BookingRepository`, `SlotRequest` and `BookingResponse`.
2. Add the locking query to `SlotRepository`:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select s from Slot s where s.id = :id")
Optional<Slot> findByIdForUpdate(Long id);
```

3. Write `BookingService` with `book`. Put `@Transactional(isolation = Isolation.READ_COMMITTED)` on the class.

```java
public BookingResponse book(Long slotId, Long userId) {
    Slot slot = slots.findByIdForUpdate(slotId)          // 1. lock, or wait for the lock
            .orElseThrow(() -> new NotFoundException("Slot not found"));
    if (slot.hasStarted()) {                             // 2. check the rules
        throw new ConflictException("This slot has already started");
    }
    if (slot.getStatus() == SlotStatus.BOOKED) {
        throw new ConflictException("This slot is already booked. You can join its waitlist");
    }
    slot.setStatus(SlotStatus.BOOKED);                   // 3. save the changes
    Booking booking = bookings.save(new Booking(slot, users.getReferenceById(userId)));
    return BookingResponse.from(booking);
}                                                        // 4. commit, and the lock opens
```

4. Add `cancel`. Find the slot id, lock the slot, and only then load the booking. For today, it always sets the slot back to `AVAILABLE`.
5. Add `listMine`, then write `BookingController`. Take the user id from the token, never from the request body. Otherwise anyone could book as someone else.

## Check

Register a second user, Ravi, and save the token as `RAVI`. Tokens last an hour, so log in again if you get a 401.

- [ ] Asha books slot 1: 201
- [ ] Ravi books slot 1: 409
- [ ] Ravi cancels Asha's booking: 404
- [ ] Asha cancels it: 204, and the slot is `AVAILABLE` again

Now send 20 bookings for slot 2 at the same time:

```bash
seq 20 | xargs -P 20 -I{} curl -s -o /dev/null -w '%{http_code}\n' \
  -X POST localhost:8080/api/bookings -H "Authorization: Bearer $ASHA" \
  -H "Content-Type: application/json" -d '{"slotId":2}' | sort | uniq -c
```

- [ ] You see one 201 and nineteen 409

## See the lock with your own eyes

Open MySQL in a second terminal and hold the lock yourself:

```sql
USE my_slotrelay;
START TRANSACTION;
SELECT * FROM slots WHERE id = 3 FOR UPDATE;
```

Book slot 3 from the first terminal. The request hangs. Type `COMMIT;` in MySQL within 50 seconds, and the booking finishes at once. Try it again with slot 5 locked, and book slot 4: it does not wait, because it is a different row.

## Before you stop

Close the code and answer these aloud:

- What goes wrong if two people read AVAILABLE at the same moment?
- At which line does the second request wait, and what wakes it up?
- Why does the code check the status after taking the lock, not before?

Then save your work:

```bash
git add .
git commit -m "Add booking and cancelling with a row lock"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 3](day-3.md) · [All days](README.md) · [Day 5](day-5.md)
