package org.tds.enterprise.domain.partner.contract.vo;

/**
 * 伙伴邀请视图对象。
 */
public record PartnerInvitationVO(
        String invitationCode,
        String partnerOrgId,
        String invitedEmail,
        String invitedBy,
        String status,
        String expireAt,
        String acceptedAt) {
}
