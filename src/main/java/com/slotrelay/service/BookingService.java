package com.slotrelay.service;

import com.slotrelay.dto.BookingResponse;
import com.slotrelay.entity.Booking;
import com.slotrelay.entity.BookingStatus;
import com.slotrelay.entity.Slot;
import com.slotrelay.entity.SlotStatus;
import com.slotrelay.entity.WaitlistEntry;
import com.slotrelay.entity.WaitlistStatus;
import com.slotrelay.exception.ConflictException;
import com.slotrelay.exception.NotFoundException;
import com.slotrelay.repository.BookingRepository;
import com.slotrelay.repository.SlotRepository;
import com.slotrelay.repository.UserRepository;
import com.slotrelay.repository.WaitlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * The heart of SlotRelay. Every method that changes a slot follows the same steps:
 * 1. start a transaction, 2. lock the slot row, 3. check the rules, 4. save the changes.
 * The lock is released when the transaction ends, and the next request then sees the new state.
 *
 * Why READ_COMMITTED: MySQL's default (REPEATABLE READ) keeps showing a transaction the data as it
 * was at its first read. After waiting for a lock, that picture can be out of date. READ_COMMITTED
 * makes each query see what other transactions have committed by then.
 */
@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class BookingService {

    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final WaitlistRepository waitlist;
    private final UserRepository users;

    public BookingService(SlotRepository slots, BookingRepository bookings,
                          WaitlistRepository waitlist, UserRepository users) {
        this.slots = slots;
        this.bookings = bookings;
        this.waitlist = waitlist;
        this.users = users;
    }

    public BookingResponse book(Long slotId, Long userId) {
        // Without the lock, two requests could both read AVAILABLE here and both book the slot.
        Slot slot = slots.findByIdForUpdate(slotId)
                .orElseThrow(() -> new NotFoundException("Slot not found"));

        if (slot.hasStarted()) {
            throw new ConflictException("This slot has already started");
        }
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new ConflictException("This slot is already booked. You can join its waitlist");
        }

        slot.setStatus(SlotStatus.BOOKED);
        Booking booking = bookings.save(new Booking(slot, users.getReferenceById(userId)));
        return BookingResponse.from(booking);
    }

    /**
     * Cancels a booking and gives the slot to the first person waiting. Both happen in one
     * transaction, so nobody can take the slot in between, and either both are saved or neither is.
     */
    public void cancel(Long bookingId, Long userId) {
        // Someone else's booking gives the same 404 as one that does not exist.
        Long slotId = bookings.findSlotId(bookingId, userId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));
        Slot slot = slots.findByIdForUpdate(slotId).orElseThrow();

        // Load the booking only now. A second cancel request that was waiting for the lock
        // must see that the first one has already cancelled it.
        Booking booking = bookings.findById(bookingId).orElseThrow();
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("This booking is already cancelled");
        }
        if (slot.hasStarted()) {
            throw new ConflictException("This slot has already started");
        }

        booking.setStatus(BookingStatus.CANCELLED);

        Optional<WaitlistEntry> next =
                waitlist.findFirstBySlotIdAndStatusOrderByIdAsc(slotId, WaitlistStatus.WAITING);
        if (next.isPresent()) {
            // The slot stays BOOKED. It only changes hands.
            next.get().setStatus(WaitlistStatus.PROMOTED);
            bookings.save(new Booking(slot, next.get().getUser()));
        } else {
            slot.setStatus(SlotStatus.AVAILABLE);
        }
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> listMine(Long userId) {
        return bookings.findAllForUser(userId).stream().map(BookingResponse::from).toList();
    }
}
