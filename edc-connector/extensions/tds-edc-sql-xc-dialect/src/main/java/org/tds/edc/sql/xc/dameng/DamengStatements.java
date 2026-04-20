package org.tds.edc.sql.xc.dameng;

import org.eclipse.edc.sql.lease.spi.LeaseStatements;
import org.eclipse.edc.sql.translation.SqlOperator;
import org.eclipse.edc.sql.translation.SqlOperatorTranslator;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static java.lang.String.join;
import static java.util.stream.Collectors.joining;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.CONTAINS;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.EQUAL;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.GREATER_THAN;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.GREATER_THAN_EQUAL;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.ILIKE;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.IN;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.LESS_THAN;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.LESS_THAN_EQUAL;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.LIKE;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.NOT_EQUAL;
import static org.eclipse.edc.spi.query.CriterionOperatorRegistry.NOT_IN;

final class DamengSql {
    private DamengSql() {
    }

    static String jsonCastOperator() {
        return "";
    }

    static String mergeInto(String tableName, List<String> columns, List<String> keyColumns) {
        return mergeInto(tableName, columns, keyColumns, Set.of());
    }

    static String mergeInto(String tableName, List<String> columns, List<String> keyColumns, Set<String> skipUpdateColumns) {
        var skipped = Set.copyOf(skipUpdateColumns);
        var sourceColumns = columns.stream()
                .map(column -> "? AS " + column)
                .collect(joining(", "));
        var onClause = keyColumns.stream()
                .map(column -> "t.%s = s.%s".formatted(column, column))
                .collect(joining(" AND "));
        var updateColumns = columns.stream()
                .filter(column -> !keyColumns.contains(column))
                .filter(column -> !skipped.contains(column))
                .map(column -> "t.%s = s.%s".formatted(column, column))
                .collect(joining(", "));
        var insertValues = columns.stream()
                .map(column -> "s." + column)
                .collect(joining(", "));

        return """
                MERGE INTO %s t
                USING (SELECT %s FROM dual) s
                ON (%s)
                WHEN MATCHED THEN UPDATE SET %s
                WHEN NOT MATCHED THEN INSERT (%s) VALUES (%s)
                """.formatted(tableName, sourceColumns, onClause, updateColumns, join(", ", columns), insertValues);
    }
}

class DamengOperatorTranslator implements SqlOperatorTranslator {
    @Override
    public SqlOperator translate(String operator) {
        return switch (operator) {
            case EQUAL -> new SqlOperator("=", Object.class);
            case NOT_EQUAL -> new SqlOperator("!=", Object.class);
            case LIKE -> new SqlOperator("LIKE", String.class);
            case ILIKE -> new SqlOperator("LIKE", String.class);
            case IN -> new SqlOperator("IN", Collection.class);
            case NOT_IN -> new SqlOperator("NOT IN", Collection.class);
            case CONTAINS -> null;
            case LESS_THAN -> new SqlOperator("<", Object.class);
            case LESS_THAN_EQUAL -> new SqlOperator("<=", Object.class);
            case GREATER_THAN -> new SqlOperator(">", Object.class);
            case GREATER_THAN_EQUAL -> new SqlOperator(">=", Object.class);
            default -> null;
        };
    }
}

class DamengLeaseStatements implements LeaseStatements {
    @Override
    public String getUpsertLeaseTemplate() {
        return """
                MERGE INTO %s t
                USING (SELECT ? AS %s, ? AS %s, ? AS %s, ? AS %s, ? AS %s, ? AS now_time FROM dual) s
                ON (t.%s = s.%s AND t.%s = s.%s)
                WHEN MATCHED THEN UPDATE SET
                    t.%s = s.%s,
                    t.%s = s.%s,
                    t.%s = s.%s
                    WHERE t.%s + t.%s < s.now_time
                WHEN NOT MATCHED THEN INSERT (%s, %s, %s, %s, %s)
                    VALUES (s.%s, s.%s, s.%s, s.%s, s.%s)
                """.formatted(
                getLeaseTableName(),
                getResourceIdColumn(), getLeasedByColumn(), getResourceKindColumn(), getLeasedAtColumn(), getLeaseDurationColumn(),
                getResourceIdColumn(), getResourceIdColumn(), getResourceKindColumn(), getResourceKindColumn(),
                getLeasedByColumn(), getLeasedByColumn(),
                getLeasedAtColumn(), getLeasedAtColumn(),
                getLeaseDurationColumn(), getLeaseDurationColumn(),
                getLeasedAtColumn(), getLeaseDurationColumn(),
                getResourceIdColumn(), getLeasedByColumn(), getResourceKindColumn(), getLeasedAtColumn(), getLeaseDurationColumn(),
                getResourceIdColumn(), getLeasedByColumn(), getResourceKindColumn(), getLeasedAtColumn(), getLeaseDurationColumn());
    }
}

class DamengAssetStatements extends org.eclipse.edc.connector.controlplane.store.sql.assetindex.schema.BaseSqlDialectStatements {
    DamengAssetStatements() {
        super(new DamengOperatorTranslator());
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }
}

class DamengPolicyStoreStatements extends org.eclipse.edc.connector.controlplane.store.sql.policydefinition.store.schema.BaseSqlDialectStatements {
    DamengPolicyStoreStatements() {
        super(new DamengOperatorTranslator());
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }
}

class DamengContractDefinitionStatements extends org.eclipse.edc.connector.controlplane.store.sql.contractdefinition.schema.BaseSqlDialectStatements {
    DamengContractDefinitionStatements() {
        super(new DamengOperatorTranslator());
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }
}

class DamengContractNegotiationStatements extends org.eclipse.edc.connector.controlplane.store.sql.contractnegotiation.store.schema.BaseSqlDialectStatements {
    DamengContractNegotiationStatements(LeaseStatements leaseStatements, Clock clock) {
        super(new DamengOperatorTranslator(), leaseStatements, clock);
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }

    @Override
    public String getUpsertNegotiationTemplate() {
        return DamengSql.mergeInto(getContractNegotiationTable(), List.of(
                getIdColumn(),
                getCorrelationIdColumn(),
                getCounterPartyIdColumn(),
                getCounterPartyAddressColumn(),
                getTypeColumn(),
                getProtocolColumn(),
                getStateColumn(),
                getStateCountColumn(),
                getStateTimestampColumn(),
                getErrorDetailColumn(),
                getContractAgreementIdFkColumn(),
                getContractOffersColumn(),
                getCallbackAddressesColumn(),
                getTraceContextColumn(),
                getCreatedAtColumn(),
                getUpdatedAtColumn(),
                getPendingColumn(),
                getProtocolMessagesColumn(),
                getParticipantContextIdColumn()), List.of(getIdColumn()));
    }

    @Override
    public String getUpsertAgreementTemplate() {
        return DamengSql.mergeInto(getContractAgreementTable(), List.of(
                getContractAgreementIdColumn(),
                getProviderAgentColumn(),
                getConsumerAgentColumn(),
                getSigningDateColumn(),
                getAssetIdColumn(),
                getPolicyColumn(),
                getAgreementParticipantContextIdColumn(),
                getContractAgreementContractIdColumn()), List.of(getContractAgreementIdColumn()));
    }
}

class DamengTransferProcessStatements extends org.eclipse.edc.connector.controlplane.store.sql.transferprocess.store.schema.BaseSqlDialectStatements {
    DamengTransferProcessStatements(LeaseStatements leaseStatements, Clock clock) {
        super(new DamengOperatorTranslator(), leaseStatements, clock);
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }

    @Override
    public String getUpsertStatement() {
        return DamengSql.mergeInto(getTransferProcessTableName(), List.of(
                getIdColumn(),
                getStateColumn(),
                getStateCountColumn(),
                getStateTimestampColumn(),
                getCreatedAtColumn(),
                getUpdatedAtColumn(),
                getTraceContextColumn(),
                getErrorDetailColumn(),
                getContentDataAddressColumn(),
                getTypeColumn(),
                getPrivatePropertiesColumn(),
                getCallbackAddressesColumn(),
                getPendingColumn(),
                getTransferTypeColumn(),
                getProtocolMessagesColumn(),
                getDataPlaneIdColumn(),
                getCorrelationIdColumn(),
                getCounterPartyAddressColumn(),
                getProtocolColumn(),
                getAssetIdColumn(),
                getContractIdColumn(),
                getDataDestinationColumn(),
                getParticipantContextIdColumn(),
                getDataplaneMetadataColumn(),
                getDataAddressAliasColumn()), List.of(getIdColumn()));
    }
}

class DamengEndpointDataReferenceEntryStatements extends org.eclipse.edc.edr.store.index.sql.schema.BaseSqlDialectStatements {
    DamengEndpointDataReferenceEntryStatements() {
        super(new DamengOperatorTranslator());
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }
}

class DamengAccessTokenDataStatements extends org.eclipse.edc.connector.dataplane.store.sql.schema.BaseSqlAccessTokenStatements {
    DamengAccessTokenDataStatements() {
        super(new DamengOperatorTranslator());
    }

    @Override
    public String getFormatAsJsonOperator() {
        return DamengSql.jsonCastOperator();
    }
}
