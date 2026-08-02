package com.supplychain.common.infrastructure.persistence.seed;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class TestSeederBean implements Seeder {
    public void  seed () {
        System.out.println("Test Seeder Bean Ran!");
    }
}
