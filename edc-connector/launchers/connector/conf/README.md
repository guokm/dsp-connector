# Connector Runtime Assets

Place FISCO BCOS certificates under `conf/certs/` before enabling blockchain support:

- `conf/certs/ca.crt`
- `conf/certs/sdk.crt`
- `conf/certs/sdk.key`
- any account PEM files required by your deployment

The connector keeps blockchain support disabled by default. Turn it on in `config.properties`
only after the certificates and contract addresses are ready.

Warehouse query templates live in `conf/warehouse-queries.properties`.
Use `queryTemplateId` in `GroupWarehouse` assets to reference a reviewed template.
Keep `tds.warehouse.allow.inline=false` in production unless you have an additional approval layer.
