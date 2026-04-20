package org.tds.warehouse;

import java.io.InputStream;

public record WarehouseQueryResult(
        InputStream inputStream,
        String assetId,
        String fileName,
        String mediaType,
        String rawQuery,
        String nodeDid,
        String transferType,
        String rewardNodeAddress,
        String rewardNodeDid,
        String connectorId,
        String connectorName,
        String publisherUserId,
        String publisherOrgId,
        String ownerDeptId,
        Runnable closeAction) {
}
