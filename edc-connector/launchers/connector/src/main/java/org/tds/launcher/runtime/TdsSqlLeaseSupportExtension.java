package org.tds.launcher.runtime;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.sql.QueryExecutor;
import org.eclipse.edc.sql.lease.BaseSqlLeaseStatements;
import org.eclipse.edc.sql.lease.SqlLeaseContextBuilderImpl;
import org.eclipse.edc.sql.lease.spi.LeaseStatements;
import org.eclipse.edc.sql.lease.spi.SqlLeaseContextBuilderProvider;

import java.time.Clock;

@Extension("TDS SQL Lease Support Extension")
public class TdsSqlLeaseSupportExtension implements ServiceExtension {
    @Override
    public String name() {
        return "TDS SQL Lease Support Extension";
    }

    @Provider
    public SqlLeaseContextBuilderProvider sqlLeaseContextBuilderProvider(ServiceExtensionContext context) {
        return new DefaultSqlLeaseContextBuilderProvider(context, Clock.systemUTC());
    }

    private record DefaultSqlLeaseContextBuilderProvider(
            ServiceExtensionContext context,
            Clock clock) implements SqlLeaseContextBuilderProvider {

        private static final LeaseStatements STATEMENTS = new BaseSqlLeaseStatements();

        @Override
        public org.eclipse.edc.sql.lease.spi.SqlLeaseContextBuilder createContextBuilder(String resourceType) {
            var transactionContext = context.getService(org.eclipse.edc.transaction.spi.TransactionContext.class);
            var queryExecutor = context.getService(QueryExecutor.class);
            return SqlLeaseContextBuilderImpl.with(transactionContext, "tds-runtime", resourceType, STATEMENTS, clock, queryExecutor);
        }

        @Override
        public LeaseStatements getStatements() {
            return STATEMENTS;
        }
    }
}
