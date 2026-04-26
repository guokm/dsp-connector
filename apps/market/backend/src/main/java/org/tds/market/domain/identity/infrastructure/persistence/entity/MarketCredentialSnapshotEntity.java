package org.tds.market.domain.identity.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("market_credential_snapshot")
public class MarketCredentialSnapshotEntity {
    @TableId
    public String credentialId;
    public String subjectType;
    public String subjectId;
    public String did;
    public String credentialType;
    public String issuerDid;
    public String credentialStatus;
    public String verifyStatus;
    public LocalDateTime issuedAt;
    public LocalDateTime expiresAt;
}
