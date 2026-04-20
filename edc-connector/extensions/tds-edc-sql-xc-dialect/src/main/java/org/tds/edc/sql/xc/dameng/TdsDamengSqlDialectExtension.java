package org.tds.edc.sql.xc.dameng;

import org.eclipse.edc.connector.controlplane.store.sql.assetindex.schema.AssetStatements;
import org.eclipse.edc.connector.controlplane.store.sql.contractdefinition.schema.ContractDefinitionStatements;
import org.eclipse.edc.connector.controlplane.store.sql.contractnegotiation.store.schema.ContractNegotiationStatements;
import org.eclipse.edc.connector.controlplane.store.sql.policydefinition.store.schema.SqlPolicyStoreStatements;
import org.eclipse.edc.connector.controlplane.store.sql.transferprocess.store.schema.TransferProcessStoreStatements;
import org.eclipse.edc.connector.dataplane.store.sql.schema.AccessTokenDataStatements;
import org.eclipse.edc.edr.store.index.sql.schema.EndpointDataReferenceEntryStatements;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.sql.lease.spi.LeaseStatements;

import java.time.Clock;

/**
 * Provides Dameng SQL statement implementations for the EDC SQL stores used by
 * the TDS connector. This module is intentionally not wired into the launcher
 * yet; adding it to the runtime classpath makes these providers override the
 * default Postgres statement providers.
 */
@Extension(TdsDamengSqlDialectExtension.NAME)
public class TdsDamengSqlDialectExtension implements ServiceExtension {
    public static final String NAME = "TDS EDC SQL XC Dialect - Dameng";
    public static final String KIND_SETTING = "tds.edc.sql.xc.kind";
    public static final String SCHEMA_AUTOCREATE_SETTING = "edc.sql.schema.autocreate";

    @Setting(description = "The domestic database dialect kind for EDC SQL stores.", key = KIND_SETTING, defaultValue = "dameng")
    private String kind;

    @Inject
    private Clock clock;

    private final DamengLeaseStatements leaseStatements = new DamengLeaseStatements();

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        if (!"dameng".equalsIgnoreCase(kind)) {
            throw new EdcException("Unsupported TDS XC SQL dialect kind '%s'. This first module version only supports 'dameng'.".formatted(kind));
        }

        if (context.getSetting(SCHEMA_AUTOCREATE_SETTING, false)) {
            context.getMonitor().warning("Dameng dialect is enabled while edc.sql.schema.autocreate=true. "
                    + "For the first Dameng version, run schema/dameng/tds-edc-state-schema.sql manually and set autocreate=false.");
        }

        context.getMonitor().info("TDS Dameng SQL dialect providers initialized for EDC SQL stores.");
    }

    @Provider
    public LeaseStatements leaseStatements() {
        return leaseStatements;
    }

    @Provider
    public AssetStatements assetStatements() {
        return new DamengAssetStatements();
    }

    @Provider
    public SqlPolicyStoreStatements policyStoreStatements() {
        return new DamengPolicyStoreStatements();
    }

    @Provider
    public ContractDefinitionStatements contractDefinitionStatements() {
        return new DamengContractDefinitionStatements();
    }

    @Provider
    public ContractNegotiationStatements contractNegotiationStatements() {
        return new DamengContractNegotiationStatements(leaseStatements, clock);
    }

    @Provider
    public TransferProcessStoreStatements transferProcessStoreStatements() {
        return new DamengTransferProcessStatements(leaseStatements, clock);
    }

    @Provider
    public EndpointDataReferenceEntryStatements edrStatements() {
        return new DamengEndpointDataReferenceEntryStatements();
    }

    @Provider
    public AccessTokenDataStatements accessTokenDataStatements() {
        return new DamengAccessTokenDataStatements();
    }
}
