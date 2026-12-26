package com.slotrelay;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts the whole app against a real MySQL database, because row locks are what we want to test.
 * The tests are not @Transactional: that would hide the data from the other threads.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void emptyDatabase() {
        for (String table : new String[] {"waitlist_entries", "bookings", "slots", "courts", "users"}) {
            jdbc.update("DELETE FROM " + table);
        }
    }
}
