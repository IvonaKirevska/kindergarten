package com.example.kindergarten;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.security.jwt-secret=test-jwt-signing-key-must-be-at-least-32-bytes-long")
class KindergartenApplicationTests {

    @Test
    void contextLoads() {
    }

}
