package com.slotrelay;

import com.slotrelay.dto.BookingResponse;
import com.slotrelay.dto.WaitlistResponse;
import com.slotrelay.entity.BookingStatus;
import com.slotrelay.entity.Role;
import com.slotrelay.entity.User;
import com.slotrelay.exception.ConflictException;
import com.slotrelay.repository.BookingRepository;
import com.slotrelay.repository.UserRepository;
import com.slotrelay.service.BookingService;
import com.slotrelay.service.CourtService;
import com.slotrelay.service.WaitlistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class BookingConcurrencyTest extends IntegrationTest {

    @Autowired
    CourtService courtService;
    @Autowired
    BookingService bookingService;
    @Autowired
    WaitlistService waitlistService;
    @Autowired
    UserRepository users;
    @Autowired
    BookingRepository bookings;

    Long slotId;

    @BeforeEach
    void createSlot() {
        Long courtId = courtService.createCourt("Court A").id();
        slotId = courtService.createSlots(courtId, LocalDate.now().plusDays(1)).get(0).id();
    }

    @Test
    void onlyOneOfManySimultaneousBookingsSucceeds() throws Exception {
        List<Callable<BookingResponse>> attempts = new ArrayList<>();
        for (Long userId : createUsers(50)) {
            attempts.add(() -> bookingService.book(slotId, userId));
        }

        List<BookingResponse> succeeded = runAtTheSameTime(attempts);

        assertThat(succeeded).hasSize(1);
        assertThat(bookings.countBySlotIdAndStatus(slotId, BookingStatus.CONFIRMED)).isEqualTo(1);
    }

    @Test
    void cancellingTwiceAtTheSameTimePromotesOnlyOnePerson() throws Exception {
        List<Long> people = createUsers(3);
        Long owner = people.get(0);
        Long bookingId = bookingService.book(slotId, owner).id();
        waitlistService.join(slotId, people.get(1));
        waitlistService.join(slotId, people.get(2));

        Callable<Boolean> cancel = () -> {
            bookingService.cancel(bookingId, owner);
            return true;
        };
        List<Boolean> succeeded = runAtTheSameTime(List.of(cancel, cancel, cancel, cancel));

        assertThat(succeeded).hasSize(1);
        assertThat(bookings.countBySlotIdAndStatus(slotId, BookingStatus.CONFIRMED)).isEqualTo(1);
        assertThat(waitlistService.listMine(people.get(2))).hasSize(1);
    }

    @Test
    void simultaneousJoinsGetDifferentPositionsAndArePromotedInThatOrder() throws Exception {
        Long owner = createUsers(1).get(0);
        bookingService.book(slotId, owner);

        // Remember who got which position: queue[0] is the user at position 1.
        Long[] queue = new Long[20];
        List<Callable<WaitlistResponse>> joins = new ArrayList<>();
        for (Long userId : createUsers(20)) {
            joins.add(() -> {
                WaitlistResponse entry = waitlistService.join(slotId, userId);
                queue[(int) entry.position() - 1] = userId;
                return entry;
            });
        }
        List<WaitlistResponse> joined = runAtTheSameTime(joins);

        assertThat(joined).extracting(WaitlistResponse::position)
                .containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 20).mapToObj(i -> (long) i).toList());

        // Each cancellation must hand the slot to the next person in the queue.
        Long current = owner;
        for (Long next : queue) {
            bookingService.cancel(confirmedBookingOf(current), current);
            assertThat(confirmedBookingOf(next)).isNotNull();
            current = next;
        }
    }

    private Long confirmedBookingOf(Long userId) {
        return bookingService.listMine(userId).stream()
                .filter(b -> b.status() == BookingStatus.CONFIRMED)
                .map(BookingResponse::id)
                .findFirst().orElse(null);
    }

    private List<Long> createUsers(int count) {
        long offset = users.count();
        return IntStream.range(0, count)
                .mapToObj(i -> users.save(new User("Player", "player" + (offset + i) + "@example.com",
                        "not-a-real-hash", Role.USER)).getId())
                .toList();
    }

    /**
     * Runs each task on its own thread and returns the results of those that succeeded.
     * A ConflictException is an expected "no". Any other exception fails the test.
     */
    private <T> List<T> runAtTheSameTime(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        // Threads wait at this gate, so that they all start together instead of one by one.
        CountDownLatch gate = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    gate.await();
                    return task.call();
                }));
            }
            gate.countDown();

            List<T> succeeded = new ArrayList<>();
            for (Future<T> future : futures) {
                try {
                    succeeded.add(future.get());
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(ConflictException.class);
                }
            }
            return succeeded;
        } finally {
            pool.shutdownNow();
        }
    }
}
