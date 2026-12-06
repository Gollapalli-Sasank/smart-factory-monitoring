package com.smartfactory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartFactoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmartFactoryApplication.class, args);
    }
}
