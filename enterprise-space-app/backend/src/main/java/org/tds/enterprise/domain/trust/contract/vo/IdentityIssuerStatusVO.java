package org.tds.enterprise.domain.trust.contract.vo;

import java.util.List;

/**
 * 底座身份签发服务状态视图。
 */
public record IdentityIssuerStatusVO(
        String service,
        Boolean enabled,
        Boolean ready,
        String issuerDid,
        String issuerName,
        String protocolMode,
        List<String> supportedFormats,
        List<String> supportedCredentialTypes,
        String message,
        String lastError) {
}
