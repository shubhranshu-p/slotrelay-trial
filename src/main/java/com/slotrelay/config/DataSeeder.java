package com.slotrelay.config;

import com.slotrelay.entity.Role;
import com.slotrelay.entity.User;
import com.slotrelay.repository.CourtRepository;
import com.slotrelay.repository.UserRepository;
import com.slotrelay.service.CourtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** On first start, creates an admin and two courts with a week of slots, so there is something to book. */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final CourtRepository courts;
    private final CourtService courtService;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DataSeeder(UserRepository users, CourtRepository courts, CourtService courtService,
                      PasswordEncoder passwordEncoder,
                      @Value("${slotrelay.admin.email}") String adminEmail,
                      @Value("${slotrelay.admin.password}") String adminPassword) {
        this.users = users;
        this.courts = courts;
        this.courtService = courtService;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (!users.existsByEmail(adminEmail)) {
            users.save(new User("Admin", adminEmail, passwordEncoder.encode(adminPassword), Role.ADMIN));
        }
        if (courts.count() == 0) {
            for (String name : new String[] {"Court A", "Court B"}) {
                Long courtId = courtService.createCourt(name).id();
                for (int day = 1; day <= 7; day++) {
                    courtService.createSlots(courtId, LocalDate.now().plusDays(day));
                }
            }
        }
    }
}
