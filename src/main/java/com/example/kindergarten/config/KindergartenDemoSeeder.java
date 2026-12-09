package com.example.kindergarten.config;

import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.Child;
import com.example.kindergarten.domain.ClassGroup;
import com.example.kindergarten.domain.DailyNote;
import com.example.kindergarten.domain.Kindergarten;
import com.example.kindergarten.domain.MealEntry;
import com.example.kindergarten.domain.ParentChild;
import com.example.kindergarten.domain.SleepEntry;
import com.example.kindergarten.domain.TeacherClass;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.ChildRepository;
import com.example.kindergarten.repository.ClassGroupRepository;
import com.example.kindergarten.repository.DailyNoteRepository;
import com.example.kindergarten.repository.KindergartenRepository;
import com.example.kindergarten.repository.MealEntryRepository;
import com.example.kindergarten.repository.ParentChildRepository;
import com.example.kindergarten.repository.SleepEntryRepository;
import com.example.kindergarten.repository.TeacherClassRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Component
@Profile("dev")
public class KindergartenDemoSeeder implements ApplicationRunner {
    private static final String ADMIN_EMAIL = "admin@demo.kindergarten.test";
    private static final String TEACHER_ONE_EMAIL = "anna.teacher@demo.kindergarten.test";
    private static final String TEACHER_TWO_EMAIL = "marko.teacher@demo.kindergarten.test";
    private static final String PARENT_ONE_EMAIL = "mila.parent@demo.kindergarten.test";
    private static final String PARENT_TWO_EMAIL = "ivan.parent@demo.kindergarten.test";
    private static final List<String> DEMO_ACCOUNT_EMAILS = List.of(
            ADMIN_EMAIL, TEACHER_ONE_EMAIL, TEACHER_TWO_EMAIL, PARENT_ONE_EMAIL, PARENT_TWO_EMAIL);

    private final KindergartenRepository kindergartens;
    private final AppUserRepository users;
    private final ClassGroupRepository classGroups;
    private final ChildRepository children;
    private final TeacherClassRepository teacherClasses;
    private final ParentChildRepository parentChildren;
    private final MealEntryRepository meals;
    private final SleepEntryRepository sleepEntries;
    private final DailyNoteRepository dailyNotes;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public KindergartenDemoSeeder(
            KindergartenRepository kindergartens,
            AppUserRepository users,
            ClassGroupRepository classGroups,
            ChildRepository children,
            TeacherClassRepository teacherClasses,
            ParentChildRepository parentChildren,
            MealEntryRepository meals,
            SleepEntryRepository sleepEntries,
            DailyNoteRepository dailyNotes,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.demo-password}") String demoPassword) {
        this.kindergartens = kindergartens;
        this.users = users;
        this.classGroups = classGroups;
        this.children = children;
        this.teacherClasses = teacherClasses;
        this.parentChildren = parentChildren;
        this.meals = meals;
        this.sleepEntries = sleepEntries;
        this.dailyNotes = dailyNotes;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var existingAdmin = users.findByEmailIgnoreCase(ADMIN_EMAIL);
        if (existingAdmin.isPresent()) {
            for (String email : DEMO_ACCOUNT_EMAILS) {
                users.findByEmailIgnoreCase(email).ifPresent(user -> {
                    user.setPasswordHash(passwordEncoder.encode(demoPassword));
                    user.setStatus(AppUser.Status.ACTIVE);
                });
            }
            users.flush();
            return;
        }

        Kindergarten kindergarten = kindergartens.saveAndFlush(new Kindergarten("Little Explorers Kindergarten"));
        AppUser admin = createUser(kindergarten, ADMIN_EMAIL, "Demo Administrator", AppUser.Role.ADMIN);
        AppUser teacherOne = createUser(kindergarten, TEACHER_ONE_EMAIL, "Anna Petrova", AppUser.Role.TEACHER);
        AppUser teacherTwo = createUser(kindergarten, TEACHER_TWO_EMAIL, "Marko Iliev", AppUser.Role.TEACHER);
        AppUser parentOne = createUser(kindergarten, PARENT_ONE_EMAIL, "Mila Stojanovska", AppUser.Role.PARENT);
        AppUser parentTwo = createUser(kindergarten, PARENT_TWO_EMAIL, "Ivan Petrov", AppUser.Role.PARENT);
        users.saveAllAndFlush(List.of(admin, teacherOne, teacherTwo, parentOne, parentTwo));

        ClassGroup sunflowers = new ClassGroup(kindergarten, "Sunflowers");
        ClassGroup rainbows = new ClassGroup(kindergarten, "Rainbows");
        classGroups.saveAllAndFlush(List.of(sunflowers, rainbows));
        teacherClasses.saveAllAndFlush(List.of(
                new TeacherClass(teacherOne, sunflowers),
                new TeacherClass(teacherTwo, rainbows)));

        Child elena = createChild(kindergarten, sunflowers, "Elena", "Petrova", LocalDate.of(2022, 4, 12));
        Child daniel = createChild(kindergarten, sunflowers, "Daniel", "Stojanov", LocalDate.of(2021, 11, 3));
        Child sofia = createChild(kindergarten, rainbows, "Sofia", "Petrov", LocalDate.of(2022, 7, 21));
        Child luka = createChild(kindergarten, rainbows, "Luka", "Nikolov", LocalDate.of(2021, 9, 8));
        children.saveAllAndFlush(List.of(elena, daniel, sofia, luka));

        parentChildren.saveAllAndFlush(List.of(
                new ParentChild(parentOne, elena, "mother"),
                new ParentChild(parentOne, daniel, "mother"),
                new ParentChild(parentTwo, sofia, "father"),
                new ParentChild(parentTwo, luka, "father")));

        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        meals.saveAll(List.of(
                meal(kindergarten, elena, teacherOne, now.minusSeconds(3600),
                        MealEntry.MealType.LUNCH, MealEntry.AmountEaten.MOST, "Enjoyed the vegetable soup."),
                meal(kindergarten, sofia, teacherTwo, now.minusSeconds(5400),
                        MealEntry.MealType.SNACK, MealEntry.AmountEaten.ALL, "Had fruit and yogurt.")));

        sleepEntries.saveAll(List.of(
                sleep(kindergarten, elena, teacherOne,
                        now.minusSeconds(7200), now.minusSeconds(3600), "Slept well."),
                sleep(kindergarten, daniel, teacherOne,
                        now.minusSeconds(1800), null, "Nap in progress.")));

        DailyNote elenaNote = new DailyNote(kindergarten, elena, today);
        elenaNote.setMood(DailyNote.Mood.HAPPY);
        elenaNote.setText("Joined the music activity and played with friends.");
        elenaNote.setCreatedBy(teacherOne);

        DailyNote sofiaNote = new DailyNote(kindergarten, sofia, today);
        sofiaNote.setMood(DailyNote.Mood.CALM);
        sofiaNote.setText("Enjoyed story time and outdoor play.");
        sofiaNote.setCreatedBy(teacherTwo);
        dailyNotes.saveAll(List.of(elenaNote, sofiaNote));
    }

    private AppUser createUser(Kindergarten kindergarten, String email, String name, AppUser.Role role) {
        AppUser user = new AppUser(kindergarten, email, name, role);
        user.setPasswordHash(passwordEncoder.encode(demoPassword));
        user.setStatus(AppUser.Status.ACTIVE);
        user.setPrivacyAcceptedAt(Instant.now());
        return user;
    }

    private Child createChild(
            Kindergarten kindergarten, ClassGroup group, String firstName, String lastName, LocalDate birthDate) {
        Child child = new Child(kindergarten, firstName, lastName);
        child.setClassGroup(group);
        child.setBirthDate(birthDate);
        child.setPhotoConsent(false);
        return child;
    }

    private MealEntry meal(
            Kindergarten kindergarten,
            Child child,
            AppUser teacher,
            Instant eatenAt,
            MealEntry.MealType type,
            MealEntry.AmountEaten amount,
            String note) {
        MealEntry entry = new MealEntry(kindergarten, child, eatenAt, type, amount);
        entry.setNote(note);
        entry.setCreatedBy(teacher);
        return entry;
    }

    private SleepEntry sleep(
            Kindergarten kindergarten, Child child, AppUser teacher, Instant start, Instant end, String note) {
        SleepEntry entry = new SleepEntry(kindergarten, child, start);
        entry.setEndTime(end);
        entry.setNote(note);
        entry.setCreatedBy(teacher);
        return entry;
    }
}
