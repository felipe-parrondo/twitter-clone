package com.flock.twitter.auth;

import com.flock.twitter.common.ConflictException;
import com.flock.twitter.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {

    @Test
    @SuppressWarnings("deprecation")
    void reportsAConflictWhenTheSameAccountIsInsertedAtTheSameMoment() {
        UserRepository users = mock();
        when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("users_email_unique"));
        var service = new RegistrationService(users, NoOpPasswordEncoder.getInstance());

        assertThatExceptionOfType(ConflictException.class).isThrownBy(() ->
                service.register(new RegisterRequest("ada@example.com", "ada", "Ada", "correct horse")));
    }
}
