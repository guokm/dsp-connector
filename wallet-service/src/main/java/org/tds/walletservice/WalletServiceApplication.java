package org.tds.walletservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.tds.walletservice.config.WalletProperties;

@SpringBootApplication
@MapperScan("org.tds.walletservice.persistence")
@EnableConfigurationProperties(WalletProperties.class)
public class WalletServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(WalletServiceApplication.class, args);
    }
}
