package com.breezystall.common.infrastructure.persistence.bootstrap;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class TestBootstrapBean implements BootstrapTask {
    @Override
    public void execute() {
        System.out.println("Test Bootstrap Bean ran!");
    }
}
