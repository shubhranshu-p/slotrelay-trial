package com.slotrelay.dto;

import com.slotrelay.entity.Booking;
import com.slotrelay.entity.BookingStatus;
import com.slotrelay.entity.Slot;

import java.time.LocalDateTime;

public record BookingResponse(Long id, Long slotId, String court, LocalDateTime startTime, BookingStatus status) {

    public static BookingResponse from(Booking booking) {
        Slot slot = booking.getSlot();
        return new BookingResponse(booking.getId(), slot.getId(), slot.getCourt().getName(),
                slot.getStartTime(), booking.getStatus());
    }
}
