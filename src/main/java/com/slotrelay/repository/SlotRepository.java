package com.slotrelay.repository;

import com.slotrelay.entity.Slot;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    /**
     * Loads a slot and locks its row until the transaction ends
     * (SQL: SELECT ... FOR UPDATE). Anyone else who calls this for the same
     * slot waits here, so changes to one slot happen one at a time.
     * Other slots are not affected.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Slot s where s.id = :id")
    Optional<Slot> findByIdForUpdate(Long id);

    List<Slot> findByCourtIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTime(
            Long courtId, LocalDateTime from, LocalDateTime to);

    boolean existsByCourtIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            Long courtId, LocalDateTime from, LocalDateTime to);
}
