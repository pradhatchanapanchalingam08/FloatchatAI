package com.floatchat.backend.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    @Test
    void blocksAfterMaxFailuresAndResetsOnSuccess() {
        LoginRateLimiter limiter = new LoginRateLimiter(3, 10);
        String key = "1.2.3.4|a@b.c";
        assertThat(limiter.isBlocked(key)).isFalse();
        limiter.recordFailure(key);
        limiter.recordFailure(key);
        assertThat(limiter.isBlocked(key)).isFalse();
        limiter.recordFailure(key);
        assertThat(limiter.isBlocked(key)).isTrue();
        assertThat(limiter.isBlocked("other|key")).isFalse();
        limiter.reset(key);
        assertThat(limiter.isBlocked(key)).isFalse();
    }
}
