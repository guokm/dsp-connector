package org.tds.enterprise.domain.asset.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 资产交付配置实体。
 */
@Data
@TableName("asset_delivery_config")
public class AssetDeliveryConfigEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String configId;
    private String publishOrderNo;
    private String deliveryType;
    private String callbackUrl;
    private String scheduleExpression;
    private LocalDateTime updatedAt;
}
