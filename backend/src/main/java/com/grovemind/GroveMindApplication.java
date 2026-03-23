package com.grovemind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GroveMindApplication {
    public static void main(String[] args) {
        SpringApplication.run(GroveMindApplication.class, args);
    }
}
