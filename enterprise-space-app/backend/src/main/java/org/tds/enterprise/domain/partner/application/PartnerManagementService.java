package org.tds.enterprise.domain.partner.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationAcceptDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationCreateDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerUserSaveDTO;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.foundation.integration.service.PartnerWalletSyncResult;
import org.tds.enterprise.foundation.integration.service.TdsIdentityIntegrationService;
import org.tds.enterprise.foundation.integration.service.TdsWalletIntegrationService;

/**
 * 伙伴接入管理服务。
 */
@Service
public class PartnerManagementService {
    private final PartnerRepository partnerRepository;
    private final TdsIdentityIntegrationService tdsIdentityIntegrationService;
    private final TdsWalletIntegrationService tdsWalletIntegrationService;

    public PartnerManagementService(
            PartnerRepository partnerRepository,
            TdsIdentityIntegrationService tdsIdentityIntegrationService,
            TdsWalletIntegrationService tdsWalletIntegrationService) {
        this.partnerRepository = partnerRepository;
        this.tdsIdentityIntegrationService = tdsIdentityIntegrationService;
        this.tdsWalletIntegrationService = tdsWalletIntegrationService;
    }

    public Object listOrganizations(PageQueryDTO queryDTO) {
        return partnerRepository.pageOrganizations(queryDTO);
    }

    public Object saveOrganization(PartnerOrganizationSaveDTO command) {
        return partnerRepository.saveOrganization(command);
    }

    public Object updateOrganization(PartnerOrganizationSaveDTO command) {
        return partnerRepository.updateOrganization(command);
    }

    public Object listInvitations(PageQueryDTO queryDTO) {
        return partnerRepository.pageInvitations(queryDTO);
    }

    public Object invite(PartnerInvitationCreateDTO command, String operatorName) {
        return partnerRepository.createInvitation(command, operatorName);
    }

    public Object acceptInvite(PartnerInvitationAcceptDTO command) {
        return partnerRepository.acceptInvitation(command);
    }

    public Object completeCertification(PartnerCertificationDTO command) {
        var organization = partnerRepository.findOrganization(command.partnerOrgId())
                .orElseThrow(() -> new BusinessException("未找到伙伴机构"));
        var identityResult = tdsIdentityIntegrationService.registerPartnerIdentity(
                command.partnerOrgId(),
                organization.getName(),
                command.creditCode(),
                command.legalPerson());
        var walletResult = identityResult.success()
                ? tdsWalletIntegrationService.ensurePartnerWallet(command.partnerOrgId(), organization.getName(), identityResult.did())
                : new PartnerWalletSyncResult(null, "PENDING", 10000, "可信身份尚未同步成功，暂不创建钱包");
        return partnerRepository.completeCertification(command, identityResult, walletResult);
    }

    public Object listUsers(PageQueryDTO queryDTO) {
        return partnerRepository.pageUsers(queryDTO);
    }

    public Object saveUser(PartnerUserSaveDTO command) {
        return partnerRepository.savePartnerUser(command);
    }

    public Object updateUser(PartnerUserSaveDTO command) {
        return partnerRepository.updatePartnerUser(command);
    }

    public void deleteUser(String partnerUserId) {
        partnerRepository.deletePartnerUser(partnerUserId);
    }

    public void resetPassword(String partnerUserId, String password) {
        partnerRepository.resetPartnerPassword(partnerUserId, password);
    }
}
