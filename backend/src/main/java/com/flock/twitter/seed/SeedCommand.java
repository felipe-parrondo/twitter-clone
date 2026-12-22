package com.flock.twitter.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Starting the application with the "seed" profile seeds the database and exits. */
@Component
@Profile("seed")
class SeedCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedCommand.class);

    private final Seeder seeder;
    private final ConfigurableApplicationContext application;

    SeedCommand(Seeder seeder, ConfigurableApplicationContext application) {
        this.seeder = seeder;
        this.application = application;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (seeder.seed()) {
            log.info("Seeded the database. The README lists the accounts you can log in with.");
        } else {
            log.info("The database already has users, so nothing was added.");
        }
        application.close();
    }
}
