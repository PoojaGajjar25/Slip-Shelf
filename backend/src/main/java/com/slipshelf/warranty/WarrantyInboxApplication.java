package com.slipshelf.warranty;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class WarrantyInboxApplication {
    public static void main(String[] args) {
        SpringApplication.run(WarrantyInboxApplication.class, args);
    }
}
