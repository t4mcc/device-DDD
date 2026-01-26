package org.dxy.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.dxy")
public class Application {
    public static void main(String[] args){
        SpringApplication.run(Application.class);
    }
}
