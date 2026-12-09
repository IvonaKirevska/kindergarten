package com.example.kindergarten;

import com.example.kindergarten.auth.AuthService;
import com.example.kindergarten.config.KindergartenDemoSeeder;
import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.KindergartenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "app.security.jwt-secret=test-jwt-signing-key-must-be-at-least-32-bytes-long"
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

    @Autowired
    private AuthService authService;

    @Value("${app.seed.demo-password}")
    private String demoPassword;

    @Test
    void seedsDemoAccountsAndChildrenOnlyOnce() throws Exception {
        AppUser admin = users.findByEmailIgnoreCase("admin@demo.kindergarten.test").orElseThrow();
        assertEquals(AppUser.Role.ADMIN, admin.getRole());
        assertEquals(AppUser.Status.ACTIVE, admin.getStatus());
        assertTrue(passwordEncoder.matches(demoPassword, admin.getPasswordHash()));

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
    void restoresConfiguredPasswordAndLoginForAllExistingDemoAccounts() {
        var emails = java.util.List.of(
                "admin@demo.kindergarten.test",
                "anna.teacher@demo.kindergarten.test",
                "marko.teacher@demo.kindergarten.test",
                "mila.parent@demo.kindergarten.test",
                "ivan.parent@demo.kindergarten.test");
        for (String email : emails) {
            AppUser user = users.findByEmailIgnoreCase(email).orElseThrow();
            user.setPasswordHash(passwordEncoder.encode("incorrect-test-password"));
            user.setStatus(AppUser.Status.DISABLED);
        }
        users.flush();

        seeder.run(new DefaultApplicationArguments(new String[0]));

        for (String email : emails) {
            AppUser restoredUser = users.findByEmailIgnoreCase(email).orElseThrow();
            assertEquals(AppUser.Status.ACTIVE, restoredUser.getStatus());
            assertTrue(passwordEncoder.matches(demoPassword, restoredUser.getPasswordHash()));
            assertTrue(!authService.login(email, demoPassword).accessToken().isBlank());
        }
    }
}
