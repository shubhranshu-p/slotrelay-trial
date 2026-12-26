package com.slotrelay.repository;

import com.slotrelay.entity.Booking;
import com.slotrelay.entity.BookingStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Reads only the slot id, so the booking itself can be loaded after the slot is locked. */
    @Query("select b.slot.id from Booking b where b.id = :bookingId and b.user.id = :userId")
    Optional<Long> findSlotId(Long bookingId, Long userId);

    @Query("select b from Booking b join fetch b.slot s join fetch s.court "
            + "where b.user.id = :userId order by b.id desc")
    List<Booking> findAllForUser(Long userId);

    boolean existsBySlotIdAndUserIdAndStatus(Long slotId, Long userId, BookingStatus status);

    long countBySlotIdAndStatus(Long slotId, BookingStatus status);
}
