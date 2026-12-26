package com.slotrelay.service;

import com.slotrelay.dto.WaitlistResponse;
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

/** A first in, first out queue for each booked slot. BookingService.cancel takes people off the front. */
@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class WaitlistService {

    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final WaitlistRepository waitlist;
    private final UserRepository users;

    public WaitlistService(SlotRepository slots, BookingRepository bookings,
                           WaitlistRepository waitlist, UserRepository users) {
        this.slots = slots;
        this.bookings = bookings;
        this.waitlist = waitlist;
        this.users = users;
    }

    public WaitlistResponse join(Long slotId, Long userId) {
        // The same lock as in BookingService. It stops the slot from being freed while someone joins,
        // and it makes people join one at a time, so the order of the ids is the order of the queue.
        Slot slot = slots.findByIdForUpdate(slotId)
                .orElseThrow(() -> new NotFoundException("Slot not found"));

        if (slot.hasStarted()) {
            throw new ConflictException("This slot has already started");
        }
        if (slot.getStatus() == SlotStatus.AVAILABLE) {
            throw new ConflictException("This slot is free. Book it instead of waiting");
        }
        if (bookings.existsBySlotIdAndUserIdAndStatus(slotId, userId, BookingStatus.CONFIRMED)) {
            throw new ConflictException("You have already booked this slot");
        }
        if (waitlist.existsBySlotIdAndUserIdAndStatus(slotId, userId, WaitlistStatus.WAITING)) {
            throw new ConflictException("You are already on this waitlist");
        }

        WaitlistEntry entry = waitlist.save(new WaitlistEntry(slot, users.getReferenceById(userId)));
        return WaitlistResponse.from(entry, positionOf(entry));
    }

    public void leave(Long entryId, Long userId) {
        Long slotId = waitlist.findSlotId(entryId, userId)
                .orElseThrow(() -> new NotFoundException("Waitlist entry not found"));
        // Lock first, so that leaving cannot collide with a cancellation that is promoting this person.
        slots.findByIdForUpdate(slotId).orElseThrow();

        WaitlistEntry entry = waitlist.findById(entryId).orElseThrow();
        if (entry.getStatus() != WaitlistStatus.WAITING) {
            throw new ConflictException("You are no longer waiting for this slot");
        }
        entry.setStatus(WaitlistStatus.LEFT);
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> listMine(Long userId) {
        return waitlist.findWaitingForUser(userId).stream()
                .map(entry -> WaitlistResponse.from(entry, positionOf(entry)))
                .toList();
    }

    private long positionOf(WaitlistEntry entry) {
        return waitlist.countBySlotIdAndStatusAndIdLessThanEqual(
                entry.getSlot().getId(), WaitlistStatus.WAITING, entry.getId());
    }
}
