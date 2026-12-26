package com.slotrelay.repository;

import com.slotrelay.entity.WaitlistEntry;
import com.slotrelay.entity.WaitlistStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {

    /** The FIFO rule: among people still waiting, the lowest id joined first. */
    Optional<WaitlistEntry> findFirstBySlotIdAndStatusOrderByIdAsc(Long slotId, WaitlistStatus status);

    /** Called with the entry's own id, this gives its position in the queue, starting at 1. */
    long countBySlotIdAndStatusAndIdLessThanEqual(Long slotId, WaitlistStatus status, Long id);

    boolean existsBySlotIdAndUserIdAndStatus(Long slotId, Long userId, WaitlistStatus status);

    @Query("select w.slot.id from WaitlistEntry w where w.id = :entryId and w.user.id = :userId")
    Optional<Long> findSlotId(Long entryId, Long userId);

    @Query("select w from WaitlistEntry w join fetch w.slot s join fetch s.court "
            + "where w.user.id = :userId and w.status = com.slotrelay.entity.WaitlistStatus.WAITING order by w.id")
    List<WaitlistEntry> findWaitingForUser(Long userId);
}
