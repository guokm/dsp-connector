package org.tds.enterprise.domain.trust.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.audit.application.AuditTrailService;
import org.tds.enterprise.domain.trust.infrastructure.persistence.entity.TrustedIdentityCredentialEntity;
import org.tds.enterprise.domain.trust.infrastructure.persistence.repository.TrustRepository;

/**
 * 可信身份凭证过期提醒。
 */
@Service
public class TrustCredentialExpiryReminder {
    private final TrustRepository trustRepository;
    private final AuditTrailService auditTrailService;

    public TrustCredentialExpiryReminder(TrustRepository trustRepository, AuditTrailService auditTrailService) {
        this.trustRepository = trustRepository;
        this.auditTrailService = auditTrailService;
    }

    @Scheduled(cron = "${enterprise.trust.credential-expiry-scan-cron:0 25 9 * * *}")
    public void scheduledScan() {
        scanExpiringCredentials(30);
    }

    public Map<String, Object> scanExpiringCredentials(int days) {
        var now = LocalDate.now();
        var deadline = now.plusDays(days <= 0 ? 30 : days);
        var matched = 0;
        for (var credential : trustRepository.listAllCredentialEntities()) {
            var expirationDate = parseExpirationDate(credential);
            if (expirationDate == null || expirationDate.isBefore(now) || expirationDate.isAfter(deadline)) {
                continue;
            }
            if (!isActiveCredential(credential)) {
                continue;
            }
            matched++;
            auditTrailService.notifyUser(
                    "平台管理员",
                    "可信身份凭证即将过期",
                    "凭证 %s 将于 %s 过期，请为伙伴机构 %s 处理续期。".formatted(
                            credential.getCredentialId(),
                            credential.getExpirationDate(),
                            credential.getPartnerOrgId()));
            auditTrailService.recordOperation(
                    "TRUST_CREDENTIAL",
                    credential.getCredentialId(),
                    "扫描可信身份凭证过期提醒",
                    "系统任务",
                    "SUCCESS",
                    "凭证将在 %d 天内过期，已生成续期提醒".formatted(days <= 0 ? 30 : days));
        }
        return Map.of("scanDays", days <= 0 ? 30 : days, "matchedCredentials", matched);
    }

    private LocalDate parseExpirationDate(TrustedIdentityCredentialEntity credential) {
        if (credential == null || !StringUtils.hasText(credential.getExpirationDate())) {
            return null;
        }
        var raw = credential.getExpirationDate();
        try {
            return LocalDateTime.parse(raw).toLocalDate();
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(raw);
            } catch (DateTimeParseException ignoredAgain) {
                return null;
            }
        }
    }

    private boolean isActiveCredential(TrustedIdentityCredentialEntity credential) {
        var status = credential.getCredentialStatus();
        return "ACTIVE".equalsIgnoreCase(status) || "VALID".equalsIgnoreCase(status) || "SYNCED".equalsIgnoreCase(status);
    }
}
