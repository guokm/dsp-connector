package org.tds.enterprise.domain.catalog.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogAssetVO;
import org.tds.enterprise.domain.trust.application.TrustAccessGuardService;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.foundation.api.PageResult;
import org.tds.enterprise.foundation.tenant.TenantContextHolder;

/**
 * 目录应用服务。
 */
@Service
public class CatalogApplicationService {
    private final CatalogRepository catalogRepository;
    private final TrustAccessGuardService trustAccessGuardService;

    public CatalogApplicationService(
            CatalogRepository catalogRepository,
            TrustAccessGuardService trustAccessGuardService) {
        this.catalogRepository = catalogRepository;
        this.trustAccessGuardService = trustAccessGuardService;
    }

    public PageResult<CatalogAssetVO> list(CatalogQueryDTO queryDTO) {
        var context = TenantContextHolder.getOrDefault();
        trustAccessGuardService.requireCurrentUserTrustedAccess(
                context,
                "tds-catalog-api",
                "catalog:read",
                "CATALOG",
                "LIST");
        var pageNo = queryDTO == null || queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO == null || queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        return catalogRepository.page(queryDTO, pageNo, pageSize, context);
    }

    public Object getDetail(String assetId) {
        var context = TenantContextHolder.getOrDefault();
        trustAccessGuardService.requireCurrentUserTrustedAccess(
                context,
                "tds-catalog-api",
                "catalog:read",
                "CATALOG",
                assetId);
        var detail = catalogRepository.findDetail(assetId);
        if (detail == null) {
            throw new BusinessException("未找到目录资产详情");
        }
        return detail;
    }
}
