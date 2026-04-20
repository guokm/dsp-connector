package org.tds.enterprise.domain.tenant.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.tenant.contract.dto.DepartmentSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.EmployeeUserSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.IdentitySourceSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.RoleSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.TenantApplicationSaveDTO;
import org.tds.enterprise.domain.tenant.contract.dto.TenantSaveDTO;
import org.tds.enterprise.domain.tenant.infrastructure.persistence.repository.TenantRepository;
import org.tds.enterprise.foundation.contract.dto.PageQueryDTO;

/**
 * 租户组织管理服务。
 */
@Service
public class TenantManagementService {
    private final TenantRepository tenantRepository;

    public TenantManagementService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public Object getTenantById(String tenantId) {
        return tenantRepository.getTenantById(tenantId).orElse(null);
    }

    public Object listTenants(PageQueryDTO queryDTO) {
        return tenantRepository.pageTenants(queryDTO);
    }

    public Object saveTenant(TenantSaveDTO command) {
        return tenantRepository.saveTenant(command);
    }

    public Object updateTenant(TenantSaveDTO command) {
        return tenantRepository.updateTenant(command);
    }

    public void deleteTenant(String tenantId) {
        tenantRepository.deleteTenant(tenantId);
    }

    public void enableTenant(String tenantId) {
        tenantRepository.updateTenantStatus(tenantId, "ENABLED");
    }

    public void disableTenant(String tenantId) {
        tenantRepository.updateTenantStatus(tenantId, "DISABLED");
    }

    public Object listDepartments(PageQueryDTO queryDTO) {
        return tenantRepository.pageDepartments(queryDTO);
    }

    public Object saveDepartment(DepartmentSaveDTO command) {
        return tenantRepository.saveDepartment(command);
    }

    public Object updateDepartment(DepartmentSaveDTO command) {
        return tenantRepository.updateDepartment(command);
    }

    public void deleteDepartment(String departmentId) {
        tenantRepository.deleteDepartment(departmentId);
    }

    public Object listEmployees(PageQueryDTO queryDTO) {
        return tenantRepository.pageEmployees(queryDTO);
    }

    public Object saveEmployee(EmployeeUserSaveDTO command) {
        return tenantRepository.saveEmployee(command);
    }

    public Object updateEmployee(EmployeeUserSaveDTO command) {
        return tenantRepository.updateEmployee(command);
    }

    public void deleteEmployee(String userId) {
        tenantRepository.deleteEmployee(userId);
    }

    public Object listRoles(PageQueryDTO queryDTO) {
        return tenantRepository.pageRoles(queryDTO);
    }

    public Object saveRole(RoleSaveDTO command) {
        return tenantRepository.saveRole(command);
    }

    public Object updateRole(RoleSaveDTO command) {
        return tenantRepository.updateRole(command);
    }

    public void deleteRole(String roleId) {
        tenantRepository.deleteRole(roleId);
    }

    public Object listIdentitySources(PageQueryDTO queryDTO) {
        return tenantRepository.pageIdentitySources(queryDTO);
    }

    public List<?> listIdentitySourcesByTenant(String tenantId) {
        var resolvedTenantId = tenantRepository.findTenantIdByCodeOrId(tenantId).orElse(tenantId);
        return tenantRepository.listIdentitySourcesByTenant(resolvedTenantId);
    }

    public Object getIdentitySource(String tenantCodeOrId, String idpCode) {
        return tenantRepository.findIdentitySourceByCode(tenantCodeOrId, idpCode).orElse(null);
    }

    public String resolveTenantId(String tenantCodeOrId) {
        return tenantRepository.findTenantIdByCodeOrId(tenantCodeOrId).orElse(null);
    }

    public String resolveTenantCode(String tenantId) {
        return tenantRepository.findTenantCodeById(tenantId).orElse(tenantId);
    }

    public Object saveIdentitySource(IdentitySourceSaveDTO command) {
        return tenantRepository.saveIdentitySource(command);
    }

    public Object updateIdentitySource(IdentitySourceSaveDTO command) {
        return tenantRepository.updateIdentitySource(command);
    }

    public Object listTenantApplications(PageQueryDTO queryDTO) {
        return tenantRepository.pageTenantApplications(queryDTO);
    }

    public List<?> listTenantApplicationsByTenant(String tenantId) {
        return tenantRepository.listTenantApplicationsByTenant(tenantId);
    }

    public Object saveTenantApplication(TenantApplicationSaveDTO command) {
        return tenantRepository.saveTenantApplication(command);
    }

    public Object updateTenantApplication(TenantApplicationSaveDTO command) {
        return tenantRepository.updateTenantApplication(command);
    }
}
