package com.supplychain.common.infrastructure.persistence.bootstrap;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.stereotype.Component;

import java.util.List;


@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapRunner {


    private final List<BootstrapTask> tasks;


    @EventListener(ApplicationReadyEvent.class)
    public void run() {


        log.info("Starting database bootstrap...");


        tasks.sort(
                AnnotationAwareOrderComparator.INSTANCE
        );


        tasks.forEach(task -> {

            log.info(
                    "Executing bootstrap task: {}",
                    task.getClass().getSimpleName()
            );

            task.execute();

        });


        log.info("Database bootstrap completed.");

    }

}