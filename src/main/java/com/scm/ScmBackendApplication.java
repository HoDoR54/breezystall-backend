package com.scm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ScmBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                ScmBackendApplication.class,
                args
        );
    }
}