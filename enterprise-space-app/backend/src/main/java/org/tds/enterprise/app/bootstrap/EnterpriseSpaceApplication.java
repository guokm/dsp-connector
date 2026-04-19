package org.tds.enterprise.app.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.tds.enterprise")
public class EnterpriseSpaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnterpriseSpaceApplication.class, args);
    }
}
