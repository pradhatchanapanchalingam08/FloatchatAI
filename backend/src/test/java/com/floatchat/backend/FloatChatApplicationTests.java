package com.floatchat.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke test: the full Spring context (security, JPA on H2, services) starts. */
@SpringBootTest
@ActiveProfiles("test")
class FloatChatApplicationTests {

    @Test
    void contextLoads() {
    }
}
