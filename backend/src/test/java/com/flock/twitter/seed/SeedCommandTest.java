package com.flock.twitter.seed;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ConfigurableApplicationContext;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeedCommandTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void exitsWhetherOrNotThereWasAnythingToDo(boolean seeded) {
        Seeder seeder = mock();
        ConfigurableApplicationContext application = mock();
        when(seeder.seed()).thenReturn(seeded);

        new SeedCommand(seeder, application).run(null);

        verify(application).close();
    }
}
