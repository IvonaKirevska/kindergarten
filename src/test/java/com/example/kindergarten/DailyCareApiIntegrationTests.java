package com.example.kindergarten;

import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.Child;
import com.example.kindergarten.domain.ClassGroup;
import com.example.kindergarten.domain.Kindergarten;
import com.example.kindergarten.domain.ParentChild;
import com.example.kindergarten.domain.TeacherClass;
import com.example.kindergarten.auth.AuthService;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.ClassGroupRepository;
import com.example.kindergarten.repository.KindergartenRepository;
import com.example.kindergarten.repository.ParentChildRepository;
import com.example.kindergarten.repository.TeacherClassRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(properties = "app.security.jwt-secret=test-jwt-signing-key-must-be-at-least-32-bytes-long")
@AutoConfigureMockMvc
@Transactional
class DailyCareApiIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private KindergartenRepository kindergartens;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private ClassGroupRepository classGroups;

    @Autowired
    private ChildRepository children;

    @Autowired
    private TeacherClassRepository teacherClasses;

    @Autowired
    private ParentChildRepository parentChildren;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthService authService;

    private AppUser teacher;
    private AppUser unassignedTeacher;
    private AppUser parent;
    private Child child;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        Kindergarten kindergarten = kindergartens.saveAndFlush(new Kindergarten("Test kindergarten " + suffix));
        teacher = createUser(kindergarten, "teacher-" + suffix, AppUser.Role.TEACHER);
        unassignedTeacher = createUser(kindergarten, "other-teacher-" + suffix, AppUser.Role.TEACHER);
        parent = createUser(kindergarten, "parent-" + suffix, AppUser.Role.PARENT);
        ClassGroup group = classGroups.saveAndFlush(new ClassGroup(kindergarten, "Group " + suffix));
        child = children.saveAndFlush(new Child(kindergarten, "Test", "Child"));
        child.setClassGroup(group);
        children.saveAndFlush(child);
        teacherClasses.saveAndFlush(new TeacherClass(teacher, group));
        parentChildren.saveAndFlush(new ParentChild(parent, child, "guardian"));
    }

    @Test
    void parentCanReadLinkedChildButCannotCreateDailyEntries() throws Exception {
        mockMvc.perform(get("/api/children/{childId}/notes", child.getId())
                        .with(jwtFor(parent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(post("/api/children/{childId}/notes", child.getId())
                        .with(jwtFor(parent))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"noteDate":"2026-12-08","mood":"HAPPY","text":"Good day"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignedTeacherCanWriteAndReadDailyEntries() throws Exception {
        mockMvc.perform(post("/api/children/{childId}/meals", child.getId())
                        .with(jwtFor(teacher))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eatenAt":"2026-12-08T11:30:00Z","mealType":"LUNCH","amountEaten":"MOST"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountEaten").value("MOST"));

        mockMvc.perform(get("/api/children/{childId}/meals", child.getId())
                        .with(jwtFor(teacher)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void unassignedTeacherCannotReadAnotherClassChild() throws Exception {
        mockMvc.perform(get("/api/children/{childId}/notes", child.getId())
                        .with(jwtFor(unassignedTeacher)))
                .andExpect(status().isNotFound());
    }

    @Test
    void parentCannotReadChildFromAnotherKindergartenEvenWithAStaleLink() throws Exception {
        Kindergarten otherKindergarten = kindergartens.saveAndFlush(new Kindergarten("Other kindergarten"));
        Child otherChild = children.saveAndFlush(new Child(otherKindergarten, "Other", "Child"));
        parentChildren.saveAndFlush(new ParentChild(parent, otherChild, "guardian"));

        mockMvc.perform(get("/api/children/{childId}/notes", otherChild.getId())
                        .with(jwtFor(parent)))
                .andExpect(status().isNotFound());
    }

    @Test
    void sleepCanOnlyBeOpenOnceAndCanBeEnded() throws Exception {
        String sleep = mockMvc.perform(post("/api/children/{childId}/sleep", child.getId())
                        .with(jwtFor(teacher))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTime\":\"2026-12-08T12:00:00Z\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String entryId = java.util.regex.Pattern.compile("\"id\":\"([^\"]+)\"")
                .matcher(sleep).results().findFirst().orElseThrow().group(1);

        mockMvc.perform(post("/api/children/{childId}/sleep", child.getId())
                        .with(jwtFor(teacher))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startTime\":\"2026-12-08T12:01:00Z\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/children/{childId}/sleep/{entryId}/end", child.getId(), entryId)
                        .with(jwtFor(teacher))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"endTime\":\"2026-12-08T13:00:00Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endTime").value("2026-12-08T13:00:00Z"));
    }

    @Test
    void loginIssuesBearerAndRotatingRefreshTokens() throws Exception {
        teacher.setPasswordHash(passwordEncoder.encode("test-password"));
        users.saveAndFlush(teacher);

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + teacher.getEmail() + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(response.contains("\"accessToken\""));
        AuthService.TokenPair tokens = authService.login(teacher.getEmail(), "test-password");

        mockMvc.perform(get("/api/children")
                        .header("Authorization", "Bearer " + tokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        String refreshed = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + tokens.refreshToken() + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(refreshed.contains("\"refreshToken\""));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + tokens.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    private AppUser createUser(Kindergarten kindergarten, String emailPrefix, AppUser.Role role) {
        AppUser user = new AppUser(kindergarten, emailPrefix + "@example.test", emailPrefix, role);
        user.setStatus(AppUser.Status.ACTIVE);
        return users.saveAndFlush(user);
    }

    private RequestPostProcessor jwtFor(AppUser user) {
        return jwt().jwt(jwt -> jwt.subject(user.getId().toString()));
    }

}
