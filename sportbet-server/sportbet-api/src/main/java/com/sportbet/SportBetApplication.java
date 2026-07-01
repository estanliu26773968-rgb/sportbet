package com.sportbet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.sportbet")
@EnableScheduling
public class SportBetApplication {

    public static void main(String[] args) {
        SpringApplication.run(SportBetApplication.class, args);
    }
}
