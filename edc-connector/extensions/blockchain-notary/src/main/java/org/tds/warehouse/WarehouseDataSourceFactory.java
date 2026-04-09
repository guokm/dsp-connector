package org.tds.warehouse;

import org.eclipse.edc.connector.dataplane.spi.pipeline.DataSource;
import org.eclipse.edc.connector.dataplane.spi.pipeline.DataSourceFactory;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.types.domain.transfer.DataFlowStartMessage;

/**
 * Validates and instantiates the GroupWarehouse source type for custom warehouse pulls.
 */
public class WarehouseDataSourceFactory implements DataSourceFactory {
    public static final String TYPE = "GroupWarehouse";
    public static final String QUERY_TEMPLATE_ID = "queryTemplateId";
    public static final String QUERY_TEMPLATE_LEGACY = "queryTemplate";
    public static final String QUERY_ENDPOINT = "queryEndpoint";
    public static final String TABLE_NAME = "tableName";
    public static final String QUERY_SQL = "querySql";
    public static final String QUERY_PARAMS = "queryParams";
    public static final String QUERY_METHOD = "queryMethod";
    public static final String QUERY_BODY = "queryBody";
    public static final String HEADER_PREFIX = "header.";
    public static final String FILE_NAME = "fileName";
    public static final String MEDIA_TYPE = "mediaType";
    public static final String MOCK_DATA = "mockData";
    public static final String TIMEOUT_SECONDS = "timeoutSeconds";
    public static final String FETCH_SIZE = "fetchSize";
    public static final String NODE_DID = "nodeDid";
    public static final String TRANSFER_TYPE = "transferType";
    public static final String REWARD_NODE_ADDRESS = "rewardNodeAddress";
    public static final String REWARD_NODE_DID = "rewardNodeDid";
    public static final String PUBLISHER_USER_ID = "publisherUserId";
    public static final String PUBLISHER_ORG_ID = "publisherOrgId";
    public static final String OWNER_DEPT_ID = "ownerDeptId";
    public static final String CONNECTOR_ID = "connectorId";
    public static final String CONNECTOR_NAME = "connectorName";
    public static final String JDBC_USER = "jdbcUser";
    public static final String JDBC_PASSWORD = "jdbcPassword";

    private final Monitor monitor;
    private final WarehouseQueryService queryService;

    public WarehouseDataSourceFactory(Monitor monitor, WarehouseQueryService queryService) {
        this.monitor = monitor;
        this.queryService = queryService;
    }

    @Override
    public String supportedType() {
        return TYPE;
    }

    public boolean canHandle(DataFlowStartMessage request) {
        return TYPE.equalsIgnoreCase(request.getSourceDataAddress().getType());
    }

    @Override
    public Result<Void> validateRequest(DataFlowStartMessage request) {
        var sourceDataAddress = request.getSourceDataAddress();

        if (!canHandle(request)) {
            return Result.failure("Unsupported warehouse source type: " + sourceDataAddress.getType());
        }

        if (isBlank(sourceDataAddress.getStringProperty(MOCK_DATA))) {
            var validation = queryService.validate(request.getId(), request.getAssetId(), sourceDataAddress);
            if (validation.failed()) {
                return Result.failure(validation.getFailureMessages());
            }
        }

        return Result.success();
    }

    @Override
    public DataSource createSource(DataFlowStartMessage request) {
        monitor.info("Preparing GroupWarehouse source for asset " + request.getAssetId() + ".");
        return new WarehouseDataSource(request.getId(), request.getAssetId(), request.getSourceDataAddress(), monitor, queryService);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
