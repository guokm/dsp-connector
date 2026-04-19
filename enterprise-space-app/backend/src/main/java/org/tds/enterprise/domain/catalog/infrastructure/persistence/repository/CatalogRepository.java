package org.tds.enterprise.domain.catalog.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import org.tds.enterprise.domain.catalog.contract.dto.CatalogQueryDTO;
import org.tds.enterprise.domain.catalog.contract.vo.CatalogAssetVO;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.entity.CatalogAssetEntity;
import org.tds.enterprise.domain.catalog.infrastructure.persistence.mapper.CatalogAssetMapper;
import org.tds.enterprise.foundation.api.PageResult;

/**
 * 目录仓储。
 */
@Repository
public class CatalogRepository {
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CatalogAssetMapper catalogAssetMapper;

    public CatalogRepository(CatalogAssetMapper catalogAssetMapper) {
        this.catalogAssetMapper = catalogAssetMapper;
    }

    public PageResult<CatalogAssetVO> page(CatalogQueryDTO queryDTO, int pageNo, int pageSize) {
        var page = new Page<CatalogAssetEntity>(pageNo, pageSize);
        var wrapper = Wrappers.<CatalogAssetEntity>lambdaQuery();
        if (StringUtils.hasText(queryDTO.keyword())) {
            wrapper.and(query -> query.like(CatalogAssetEntity::getAssetName, queryDTO.keyword())
                    .or()
                    .like(CatalogAssetEntity::getDescription, queryDTO.keyword()));
        }
        if (StringUtils.hasText(queryDTO.themeDomain())) {
            wrapper.eq(CatalogAssetEntity::getThemeDomain, queryDTO.themeDomain());
        }
        if (StringUtils.hasText(queryDTO.status())) {
            wrapper.eq(CatalogAssetEntity::getStatus, queryDTO.status());
        }
        wrapper.orderByDesc(CatalogAssetEntity::getUpdatedAt).orderByDesc(CatalogAssetEntity::getHeat);
        var result = catalogAssetMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toCatalogAsset).toList(), result.getTotal(), pageNo, pageSize);
    }

    public List<CatalogAssetEntity> listTopHotAssets(int limit) {
        return catalogAssetMapper.selectList(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .orderByDesc(CatalogAssetEntity::getHeat)
                .orderByDesc(CatalogAssetEntity::getUpdatedAt)
                .last("limit " + limit));
    }

    public Map<String, Long> countByThemeDomain() {
        return catalogAssetMapper.selectList(Wrappers.<CatalogAssetEntity>lambdaQuery()
                        .orderByDesc(CatalogAssetEntity::getHeat))
                .stream()
                .collect(Collectors.groupingBy(CatalogAssetEntity::getThemeDomain, Collectors.counting()));
    }

    public Optional<LocalDateTime> findLatestSyncTime() {
        var entity = catalogAssetMapper.selectOne(Wrappers.<CatalogAssetEntity>lambdaQuery()
                .orderByDesc(CatalogAssetEntity::getUpdatedAt)
                .last("limit 1"));
        return Optional.ofNullable(entity).map(CatalogAssetEntity::getUpdatedAt);
    }

    private CatalogAssetVO toCatalogAsset(CatalogAssetEntity entity) {
        return new CatalogAssetVO(
                entity.getAssetId(),
                entity.getAssetName(),
                entity.getThemeDomain(),
                entity.getProviderName(),
                entity.getSensitivityLevel(),
                entity.getStatus(),
                entity.getDescription(),
                formatDateTime(entity.getUpdatedAt()));
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME_FORMATTER);
    }
}
