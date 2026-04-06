package org.tds.warehouse;

import org.eclipse.edc.connector.dataplane.spi.pipeline.DataSource;
import org.eclipse.edc.connector.dataplane.spi.pipeline.InputStreamDataSource;
import org.eclipse.edc.connector.dataplane.spi.pipeline.StreamResult;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.types.domain.DataAddress;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

/**
 * GroupWarehouse source implementation. Real JDBC / HTTP execution is intentionally explicit:
 * this build only supports smoke-testing with mockData until a query executor is wired in.
 */
public class WarehouseDataSource implements DataSource {
    private final String requestId;
    private final String assetId;
    private final DataAddress sourceDataAddress;
    private final Monitor monitor;
    private final WarehouseQueryService queryService;

    public WarehouseDataSource(String requestId, String assetId, DataAddress sourceDataAddress, Monitor monitor, WarehouseQueryService queryService) {
        this.requestId = requestId;
        this.assetId = assetId;
        this.sourceDataAddress = sourceDataAddress;
        this.monitor = monitor;
        this.queryService = queryService;
    }

    @Override
    public StreamResult<Stream<Part>> openPartStream() {
        var mockData = sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.MOCK_DATA);
        if (mockData != null && !mockData.isBlank()) {
            monitor.info("Serving GroupWarehouse mock data for request " + requestId + ".");
            var partName = resolvePartName();
            var part = new InputStreamDataSource(partName, new ByteArrayInputStream(mockData.getBytes(StandardCharsets.UTF_8)));
            return StreamResult.success(Stream.<Part>of(part));
        }

        var executionResult = queryService.execute(requestId, assetId, sourceDataAddress);
        if (executionResult.failed()) {
            return StreamResult.error(String.join("; ", executionResult.getFailureMessages()));
        }

        var queryResult = executionResult.getContent();
        var part = new InputStreamDataSource(queryResult.fileName(), queryResult.inputStream());
        return StreamResult.success(Stream.<Part>of(part));
    }

    @Override
    public void close() {
        // no-op, the data source is request scoped
    }

    private String resolvePartName() {
        var configuredName = sourceDataAddress.getStringProperty(WarehouseDataSourceFactory.FILE_NAME);
        if (configuredName != null && !configuredName.isBlank()) {
            return configuredName;
        }

        if (assetId != null && !assetId.isBlank()) {
            return assetId + ".csv";
        }

        return "warehouse-export.csv";
    }
}
