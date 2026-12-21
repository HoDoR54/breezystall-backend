package com.breezystall.common.infrastructure.persistence.seed;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.stereotype.Component;

import java.util.List;


@Slf4j
@Component
@RequiredArgsConstructor
public class SeederRunner implements ApplicationRunner {


    private final List<Seeder> seeders;


    @Override
    public void run(ApplicationArguments args) {


        if (!isSeedCommand(args)) {
            return;
        }


        log.info("Starting database seeding...");


        seeders.sort(
                AnnotationAwareOrderComparator.INSTANCE
        );


        seeders.forEach(seeder -> {

            log.info(
                    "Executing seeder: {}",
                    seeder.getClass().getSimpleName()
            );


            seeder.seed();

        });


        log.info("Database seeding completed.");

    }



    private boolean isSeedCommand(ApplicationArguments args) {

        return args.containsOption("seed");

    }

}