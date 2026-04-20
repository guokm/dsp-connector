package org.tds.warehouse;

import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class JdbcWarehouseQueryExecutor implements WarehouseQueryExecutor {
    private static final int PIPE_BUFFER_SIZE = 64 * 1024;

    private final Monitor monitor;

    public JdbcWarehouseQueryExecutor(Monitor monitor) {
        this.monitor = monitor;
    }

    @Override
    public boolean canHandle(WarehouseExecutionPlan executionPlan) {
        return executionPlan.mode() == WarehouseQueryMode.JDBC;
    }

    @Override
    public Result<WarehouseQueryResult> execute(WarehouseExecutionPlan executionPlan) {
        try {
            var connection = openConnection(executionPlan);
            connection.setReadOnly(true);

            var statementAndSql = prepareStatement(connection, executionPlan);
            var statement = statementAndSql.statement();
            var sql = statementAndSql.sql();
            ResultSet resultSet;
            if (statement instanceof PreparedStatement preparedStatement) {
                resultSet = preparedStatement.executeQuery();
            } else {
                resultSet = statement.executeQuery(sql);
            }

            var inputStream = new PipedInputStream(PIPE_BUFFER_SIZE);
            var outputStream = new PipedOutputStream(inputStream);

            var worker = Thread.ofPlatform()
                    .name("warehouse-jdbc-" + executionPlan.requestId())
                    .start(() -> streamResultSet(sql, resultSet, statement, connection, outputStream));

            Runnable closeAction = () -> {
                worker.interrupt();
                closeQuietly(resultSet);
                closeQuietly(statement);
                closeQuietly(connection);
            };

            return Result.success(new WarehouseQueryResult(inputStream, executionPlan.assetId(), executionPlan.fileName(), executionPlan.mediaType(),
                    sql, executionPlan.nodeDid(), executionPlan.transferType(),
                    executionPlan.rewardNodeAddress(), executionPlan.rewardNodeDid(),
                    executionPlan.connectorId(), executionPlan.connectorName(),
                    executionPlan.publisherUserId(), executionPlan.publisherOrgId(), executionPlan.ownerDeptId(), closeAction));
        } catch (Exception e) {
            return Result.failure("Failed to execute JDBC warehouse query: " + e.getMessage());
        }
    }

    private Connection openConnection(WarehouseExecutionPlan executionPlan) throws Exception {
        var jdbcUser = executionPlan.jdbcUser();
        var jdbcPassword = executionPlan.jdbcPassword();
        if (jdbcUser != null && !jdbcUser.isBlank()) {
            return DriverManager.getConnection(executionPlan.endpoint(), jdbcUser, jdbcPassword == null ? "" : jdbcPassword);
        }
        return DriverManager.getConnection(executionPlan.endpoint());
    }

    private StatementAndSql prepareStatement(Connection connection, WarehouseExecutionPlan executionPlan) throws Exception {
        if (executionPlan.sql() == null || executionPlan.sql().isBlank()) {
            var sql = "SELECT * FROM " + executionPlan.tableName();
            var statement = connection.createStatement();
            statement.setQueryTimeout(executionPlan.timeoutSeconds());
            statement.setFetchSize(executionPlan.fetchSize());
            return new StatementAndSql(statement, sql);
        }

        PreparedStatement statement = connection.prepareStatement(executionPlan.sql());
        statement.setQueryTimeout(executionPlan.timeoutSeconds());
        statement.setFetchSize(executionPlan.fetchSize());

        int index = 1;
        for (String parameter : executionPlan.queryParameters()) {
            statement.setString(index++, parameter);
        }

        return new StatementAndSql(statement, executionPlan.sql());
    }

    private void streamResultSet(String sql, ResultSet resultSet, Statement statement, Connection connection, PipedOutputStream outputStream) {
        try (resultSet; statement; connection; outputStream;
             var writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
            var metadata = resultSet.getMetaData();
            var columnCount = metadata.getColumnCount();

            for (int column = 1; column <= columnCount; column++) {
                if (column > 1) {
                    writer.write(',');
                }
                writer.write(escapeCsv(metadata.getColumnLabel(column)));
            }
            writer.newLine();

            while (!Thread.currentThread().isInterrupted() && resultSet.next()) {
                for (int column = 1; column <= columnCount; column++) {
                    if (column > 1) {
                        writer.write(',');
                    }

                    var value = resultSet.getString(column);
                    writer.write(escapeCsv(value));
                }
                writer.newLine();
            }
            writer.flush();
        } catch (IOException e) {
            monitor.warning("Warehouse JDBC stream closed while reading query [" + sql + "]: " + e.getMessage());
        } catch (Exception e) {
            monitor.warning("Warehouse JDBC query failed for [" + sql + "]: " + e.getMessage());
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        var escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\r") || escaped.contains("\"")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }

        try {
            closeable.close();
        } catch (Exception ignored) {
        }
    }

    private record StatementAndSql(Statement statement, String sql) {
    }
}
