package org.tds.enterprise.domain.partner.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.partner.contract.dto.PartnerCertificationDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationAcceptDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerInvitationCreateDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerOrganizationSaveDTO;
import org.tds.enterprise.domain.partner.contract.dto.PartnerUserSaveDTO;
import org.tds.enterprise.domain.partner.infrastructure.persistence.repository.PartnerRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 伙伴接入管理服务。
 */
@Service
public class PartnerManagementService {
    private final PartnerRepository partnerRepository;

    public PartnerManagementService(PartnerRepository partnerRepository) {
        this.partnerRepository = partnerRepository;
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
        return partnerRepository.completeCertification(command);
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
