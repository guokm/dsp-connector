package org.tds.enterprise.domain.catalog.application;

import org.springframework.stereotype.Service;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogAssetVO;
import org.tds.enterprise.foundation.exception.BusinessException;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.repository.CatalogRepository;
import org.tds.enterprise.foundation.api.PageResult;

/**
 * 目录应用服务。
 */
@Service
public class CatalogApplicationService {
    private final CatalogRepository catalogRepository;

    public CatalogApplicationService(CatalogRepository catalogRepository) {
        this.catalogRepository = catalogRepository;
    }

    public PageResult<CatalogAssetVO> list(CatalogQueryDTO queryDTO) {
        var pageNo = queryDTO.pageNo() == null || queryDTO.pageNo() <= 0 ? 1 : queryDTO.pageNo();
        var pageSize = queryDTO.pageSize() == null || queryDTO.pageSize() <= 0 ? 10 : queryDTO.pageSize();
        return catalogRepository.page(queryDTO, pageNo, pageSize);
    }

    public Object getDetail(String assetId) {
        var detail = catalogRepository.findDetail(assetId);
        if (detail == null) {
            throw new BusinessException("未找到目录资产详情");
        }
        return detail;
    }
}
