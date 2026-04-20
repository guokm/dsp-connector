# Connector Runtime Assets

Place FISCO BCOS certificates under `conf/certs/` before enabling blockchain support:

- `conf/certs/ca.crt`
- `conf/certs/sdk.crt`
- `conf/certs/sdk.key`
- `conf/certs/chain-account.pem` for transaction signing
- any additional account PEM files required by your deployment

The connector keeps blockchain support disabled by default. Turn it on in `config.properties`
only after the certificates and contract addresses are ready.

Warehouse query templates live in `conf/warehouse-queries.properties`.
The file now carries both runtime fields and maintenance metadata, and serves as the fallback source plus
the default seed for `tds_audit.warehouse_query_template`.
Use `queryTemplateId` in `GroupWarehouse` assets to reference a reviewed template.
If you want to seed MySQL manually, run `infra/sql/warehouse_query_template_seed.sql`.
Keep `tds.warehouse.allow.inline=false` in production unless you have an additional approval layer.
