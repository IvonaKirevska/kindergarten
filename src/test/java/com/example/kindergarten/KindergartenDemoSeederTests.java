package com.example.kindergarten;

import com.example.kindergarten.config.KindergartenDemoSeeder;
import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.KindergartenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "app.security.jwt-secret=test-jwt-signing-key-must-be-at-least-32-bytes-long",
        "app.seed.demo-password=SeedTestPassword123!"
})
@ActiveProfiles("dev")
class KindergartenDemoSeederTests {
    @Autowired
    private KindergartenDemoSeeder seeder;

    @Autowired
    private KindergartenRepository kindergartens;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private ChildRepository children;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void seedsDemoAccountsAndChildrenOnlyOnce() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@demo.kindergarten.test").orElseThrow();
        assertEquals(AppUser.Role.ADMIN, admin.getRole());
        assertEquals(AppUser.Status.ACTIVE, admin.getStatus());
        assertTrue(passwordEncoder.matches("SeedTestPassword123!", admin.getPasswordHash()));

        assertNotNull(users.findByEmailIgnoreCase("anna.teacher@demo.kindergarten.test").orElse(null));
        assertNotNull(users.findByEmailIgnoreCase("mila.parent@demo.kindergarten.test").orElse(null));

        var kindergarten = admin.getKindergarten();
        assertEquals(4, children.findByKindergarten_IdOrderByLastNameAscFirstNameAsc(
                kindergarten.getId()).size());

        long kindergartenCountBefore = kindergartens.count();
        seeder.run(new DefaultApplicationArguments(new String[0]));

        assertEquals(kindergartenCountBefore, kindergartens.count());
        assertEquals(4, children.findByKindergarten_IdOrderByLastNameAscFirstNameAsc(
                kindergarten.getId()).size());
    }

    @Test
    @Transactional
    void restoresConfiguredPasswordForExistingDemoAdmin() {
        AppUser admin = users.findByEmailIgnoreCase("admin@demo.kindergarten.test").orElseThrow();
        admin.setPasswordHash(passwordEncoder.encode("incorrect-test-password"));
        admin.setStatus(AppUser.Status.DISABLED);
        users.saveAndFlush(admin);

        seeder.run(new DefaultApplicationArguments(new String[0]));

        AppUser restoredAdmin = users.findByEmailIgnoreCase("admin@demo.kindergarten.test").orElseThrow();
        assertEquals(AppUser.Status.ACTIVE, restoredAdmin.getStatus());
        assertTrue(passwordEncoder.matches("SeedTestPassword123!", restoredAdmin.getPasswordHash()));
    }
}
