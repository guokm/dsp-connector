package org.tds.enterprise.app.bootstrap;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.tds.enterprise")
@MapperScan({
    "org.tds.enterprise.domain.applicationform.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.asset.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.audit.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.identity.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.partner.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.portal.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.subscription.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.tenant.infrastructure.persistence.mapper",
    "org.tds.enterprise.domain.workflow.infrastructure.persistence.mapper",
    "org.tds.enterprise.foundation.security.persistence.mapper",
    "org.tds.enterprise.foundation.integration.log.persistence.mapper"
})
public class EnterpriseSpaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnterpriseSpaceApplication.class, args);
    }
}
