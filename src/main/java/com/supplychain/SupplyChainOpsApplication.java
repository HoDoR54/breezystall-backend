package com.supplychain;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SupplyChainOpsApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                SupplyChainOpsApplication.class,
                args
        );
    }
}