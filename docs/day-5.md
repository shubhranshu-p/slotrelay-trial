# Day 5: the first come, first served waitlist

[Day 4](day-4.md) · [All days](README.md) · [Day 6](day-6.md)

**Goal:** when a booking is cancelled, the first person waiting gets the slot automatically.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Watch | One video | 25 min |
| Read | New ideas | 15 min |
| Build | The steps below | 2 h 30 min |
| Finish | Run the check and commit | 30 min |

## Watch

[Spring Transactions and @Transactional Explained](https://www.youtube.com/watch?v=lJjeSQDEwYY) (CodeSnippet by Chetan, 24 min)

## New ideas

- **FIFO** means first in, first out, like a queue at a shop.
- **Auto increment** means MySQL gives each new row the next number. A lower id joined earlier.
- **All or nothing:** cancelling and handing over the slot are one transaction. If the second step fails, the first is undone too.

## Build

1. Write `WaitlistEntry`, `WaitlistStatus` (`WAITING`, `PROMOTED`, `LEFT`), `WaitlistRepository` and `WaitlistResponse`. This one method name is the FIFO rule, and Spring writes the query from it:

```java
Optional<WaitlistEntry> findFirstBySlotIdAndStatusOrderByIdAsc(Long slotId, WaitlistStatus status);
```

2. Write `WaitlistService` with `join`, `leave` and `listMine`. Both `join` and `leave` lock the slot first, just like booking. Refuse to let someone join if the slot is free, they already hold it, or they are already waiting.
3. Change the end of `cancel` in `BookingService`:

```java
Optional<WaitlistEntry> next =
        waitlist.findFirstBySlotIdAndStatusOrderByIdAsc(slotId, WaitlistStatus.WAITING);
if (next.isPresent()) {
    next.get().setStatus(WaitlistStatus.PROMOTED);       // the slot stays BOOKED
    bookings.save(new Booking(slot, next.get().getUser()));
} else {
    slot.setStatus(SlotStatus.AVAILABLE);
}
```

4. Write `WaitlistController`.

## Check

Pick a slot that is free.

- [ ] Ravi joins the waitlist of a free slot: 409
- [ ] Asha books the slot, then Ravi joins: 201 with `"position":1`
- [ ] Asha cancels: 204
- [ ] Ravi lists bookings: the slot is there, `CONFIRMED`, without Ravi doing anything
- [ ] Ravi's waitlist is empty

## Before you stop

Close the code and answer these aloud:

- How does the code know who joined first?
- Why are the cancellation and the handover in one transaction?
- Why does joining the waitlist lock the slot too?

Then save your work:

```bash
git add .
git commit -m "Add FIFO waitlist"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 4](day-4.md) · [All days](README.md) · [Day 6](day-6.md)
