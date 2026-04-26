# EDC 资产目录与 AssetDataAddress 安全边界说明

本文说明企业或个人提供数字资产时，资产介绍、EDC Catalog、`AssetDataAddress`、真实数据源地址和业务系统交互之间的关系。

阅读本文后，应能回答这些问题：

1. 提供方是否需要把完整资产介绍都存入 EDC Catalog。
2. 消费者查询资产目录时，是否能看到 Provider 的 `AssetDataAddress`。
3. EDC 交换资产时，真实数据是怎么被查询出来的。
4. 企业协同空间当前缺少哪些“数据源配置”能力。

## 1. 核心结论

一句话：

**EDC Catalog 放“资产名片”和“合同报价”，`AssetDataAddress` 放 Provider 内部的“取数说明”。消费者通过 Catalog 查询资产时，不应该看到 Provider 的真实取数地址。**

换成业务语言：

1. 资产详情页负责让用户看懂资产。
2. EDC Catalog 负责让连接器发现资产、查看策略、选择合同报价。
3. `AssetDataAddress` 负责让 Provider Data Plane 在传输阶段知道去哪里取数。
4. 真实数据仍在提供方自己的数据库、API、文件系统、对象存储或数仓中。
5. 消费者不需要知道 Provider 的数据库地址、内部 API 地址、SQL、Token 或对象存储路径。

## 2. 三类地址不要混用

| 地址类型 | 给谁用 | 是否进入 Catalog | 用途 |
| --- | --- | --- | --- |
| 资产详情地址 | 业务用户 | 可以进入 Catalog 或企业系统详情页 | 查看业务介绍、字段说明、样例、申请说明 |
| 真实取数地址 / `AssetDataAddress` | Provider EDC / Provider Data Plane | 不应该暴露给消费者 | 传输阶段从真实数据源取数 |
| 交付地址 / 回调地址 | Consumer EDC / Consumer 企业系统 | 由交换或订阅流程提供 | 接收数据、接收订阅回调、记录执行结果 |

常见错误是把“资产详情地址”当成“真实取数地址”。这两个不是一回事。

例如：

```text
资产详情地址：
https://enterprise-space.example.com/catalog/asset-customer-risk

真实取数地址：
jdbc:mysql://risk-db.internal:3306/risk_dw
https://provider-internal.example.com/api/export/customer-risk
s3://private-bucket/risk/customer-risk.csv
```

前者可以让用户看，后者只能给 Provider 内部运行时用。

## 3. Catalog 里应该放什么

EDC Catalog 适合放“足够发现、判断、发起协商”的公开元数据。

可以放：

1. 资产编号。
2. 资产名称。
3. 摘要描述。
4. 主题域、分类、标签。
5. 内容类型，例如 `text/csv`、`application/json`。
6. 版本、更新时间、更新频率。
7. 字段概要、样例可用标识。
8. 提供方名称、连接器名称。
9. 使用策略、合同报价、申请条件。
10. 资产详情页或文档页链接。

不应该放：

1. JDBC URL。
2. 数据库账号、密码。
3. 内部 API `baseUrl`。
4. API Token、鉴权头。
5. SQL 明文。
6. 对象存储真实 bucket/key。
7. `queryTemplateId` 背后对应的内部 endpoint。
8. 私有网络地址。
9. 任何能绕过合同和传输流程直接取数的信息。

推荐理解：

```text
Catalog = 资产名片 + 使用政策 + 合同报价
企业协同空间资产详情 = 资产说明书 + 业务材料 + 审批材料
AssetDataAddress = Provider 内部取数说明
真实数据源 = 数据库 / API / 文件 / 数仓 / 对象存储
```

## 4. 消费者查询资产时是否能看到 AssetDataAddress

按正常 EDC / DSP Catalog 流程：

**消费者查不到 Provider 资产里的 `AssetDataAddress`。**

需要区分两个查询入口：

| 查询入口 | 调用方 | 能否看到 `AssetDataAddress` | 说明 |
| --- | --- | --- | --- |
| Provider Management API 查询资产 | Provider 管理员或 Provider 企业系统后端 | 可以 | 内部管理接口，用于创建、修改、查看 Provider 自己的资产 |
| Consumer DSP Catalog 查询 Provider 目录 | Consumer Connector 或 Consumer 企业系统 | 不应该看到 | 只返回公开元数据、策略、合同报价、分发方式摘要 |
| Provider 传输执行阶段 | Provider EDC / Data Plane | 可以使用 | 根据 `assetId` 找到内部 `AssetDataAddress`，再去真实数据源取数 |
| Consumer 收到传输结果 | Consumer EDC / 企业系统 | 看不到 Provider 原始取数地址 | 只拿到数据、接收结果或消费端访问地址 |

也就是说：

```text
Provider 内部资产：
  AssetProperties      可公开一部分
  AssetDataAddress     私有，Provider Data Plane 取数用
  Policy / Contract    可通过 Catalog / Offer 暴露给 Consumer

Consumer 查询 Catalog：
  能看到 Dataset / description / policy / offer / distribution
  看不到 Provider 的 endpoint / baseUrl / queryTemplateId / JDBC / SQL
```

Catalog 里可能存在 `distribution.accessService.endpointUrl` 这类字段，但它通常表达的是“访问服务”或协议服务入口，不应等同于 Provider 的真实数据库地址、内部 API 地址或文件存储地址。

## 5. EDC 交换资产时怎么取数

交换时，消费者不需要知道 Provider 的真实取数地址。

完整链路如下：

```mermaid
sequenceDiagram
    participant ProviderApp as Provider 企业系统
    participant ProviderEDC as Provider EDC
    participant ConsumerApp as Consumer 企业系统
    participant ConsumerEDC as Consumer EDC
    participant Source as Provider 真实数据源

    ProviderApp->>ProviderEDC: 发布资产：元数据 + AssetDataAddress + Policy + ContractDefinition
    ConsumerApp->>ConsumerEDC: 查询数据目录
    ConsumerEDC->>ProviderEDC: DSP Catalog Request
    ProviderEDC-->>ConsumerEDC: 返回公开元数据、策略、合同报价
    ConsumerApp->>ConsumerEDC: 选择资产并发起申请/交换
    ConsumerEDC->>ProviderEDC: Contract Negotiation
    ProviderEDC-->>ConsumerEDC: 返回 ContractAgreement
    ConsumerEDC->>ProviderEDC: Transfer Request，携带 assetId 和 contractAgreementId
    ProviderEDC->>ProviderEDC: 根据 assetId 查内部 AssetDataAddress
    ProviderEDC->>Source: Provider Data Plane 按 DataAddress 取数
    Source-->>ProviderEDC: 返回数据流/文件/API 结果
    ProviderEDC-->>ConsumerEDC: 传输数据或提供受控访问
    ConsumerEDC-->>ConsumerApp: 返回传输结果、合同号、传输号、审计信息
```

关键点：

1. Consumer 发起交换时传的是 `assetId`、`contractAgreementId`、传输方式和消费端接收配置。
2. Provider EDC 在内部根据 `assetId` 找到资产的 `AssetDataAddress`。
3. Provider Data Plane 根据 `AssetDataAddress` 去数据库、API、文件或数仓取数。
4. Provider 的真实取数地址不会返回给 Consumer。

## 6. 本项目里的对象对应关系

本项目 SDK 已经把“公开资产属性”和“内部数据地址”拆开。

`packages/tds-business-sdk/src/main/java/org/tds/sdk/TdsTypedSpaceClient.java` 中：

```java
public record AssetProperties(
        String name,
        String description,
        @JsonProperty("contenttype") String contentType,
        String version,
        String connectorId,
        String connectorName,
        String publisherUserId,
        String publisherOrgId,
        String ownerDeptId,
        String language) {
}
```

`AssetProperties` 是资产元数据，适合进入资产详情和 Catalog。

同一个文件里还有：

```java
public record AssetDataAddress(
        String type,
        String endpoint,
        String baseUrl,
        String queryTemplateId,
        String queryParams,
        String nodeDid,
        String transferType,
        String fileName,
        String mediaType) {
}
```

`AssetDataAddress` 是取数配置，传输阶段由 Provider 侧 EDC / Data Plane 使用。

Catalog 返回对象则是另一套：

```java
public record CatalogDataset(
        @JsonProperty("@id") String id,
        CatalogAssetProperties properties,
        Policy odrlPolicy,
        List<CatalogDistribution> distribution) {
}
```

这说明当前 SDK 设计上已经区分：

1. 创建资产时：可以提交 `AssetDataAddress`。
2. 查询 Catalog 时：返回 `CatalogDataset`、`properties`、`policy`、`distribution`，不直接返回 `AssetDataAddress`。

## 7. GroupWarehouse 模式怎么取数

项目中已经有自定义 `GroupWarehouse` 数据源类型，用于从数仓或业务 API 查询数据。

推荐发布资产时使用这种结构：

```json
{
  "assetId": "asset-customer-risk",
  "properties": {
    "name": "客户风险评分数据集",
    "description": "供联合风控场景使用",
    "contenttype": "text/csv",
    "version": "2026.04"
  },
  "dataAddress": {
    "type": "GroupWarehouse",
    "queryTemplateId": "customerRiskByDate",
    "queryParams": "2026-04-22|ALL",
    "nodeDid": "did:tds:warehouse-node",
    "transferType": "OUT",
    "fileName": "risk.csv",
    "mediaType": "text/csv"
  }
}
```

这里的 `queryTemplateId` 指向 Provider 侧已经配置好的查询模板。模板里可以配置：

1. JDBC endpoint。
2. HTTP endpoint。
3. SQL。
4. 表名。
5. HTTP method。
6. body template。
7. headers。
8. 文件名。
9. 媒体类型。

传输时执行逻辑：

```text
DataAddress:
  type = GroupWarehouse
  queryTemplateId = customerRiskByDate
  queryParams = 2026-04-22|ALL

Provider Data Plane:
  1. 找 customerRiskByDate 模板
  2. 解析 endpoint / sql / table / method / headers
  3. 套入 queryParams
  4. 执行 JDBC 或 HTTP 查询
  5. 输出 CSV / JSON / 文件流
  6. 交给 EDC Transfer
```

这样 Consumer 只知道资产存在、可申请、可协商、可传输，不知道 Provider 的内部数据源细节。

## 8. 当前企业协同空间的实现缺口

当前企业协同空间已经有资产草稿、发布单、申请单、审批、目录缓存、目录同步和底座发布编排，但还缺“资产数据源配置”这一块。

当前问题：

1. 资产草稿保存参数主要包括资产名、主题域、描述、交付方式、责任人。
2. 发布单表和发布单 DTO 没有完整保存 `dataAddress`。
3. 资产发布到 EDC 时，`AssetDataAddress` 仍是占位。
4. 因此 Catalog 可以展示、审批流程可以走，但真实传输取数缺少必要配置。

当前发布编排大致是：

```java
new TdsTypedSpaceClient.AssetDataAddress(
        "HttpData",
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null)
```

这表示只设置了类型，真实 `endpoint`、`baseUrl`、`queryTemplateId`、`queryParams` 等没有从企业系统传入。

## 9. 建议补齐的企业系统能力

后续企业协同空间应补齐“数据源配置”能力，建议新增以下页面或表单区块：

1. 资产草稿页：增加“数据源配置”区域。
2. 资产发布详情页：展示脱敏后的数据源配置摘要。
3. 发布审批页：审批人可以看到配置是否完整，但不能看到密钥。
4. 资产治理页：可以冻结、下线、修正数据源配置。
5. 运维配置页：维护 `GroupWarehouse` 查询模板。

建议新增或扩展数据模型：

```text
asset_source_config
- config_id
- draft_id
- publish_order_no
- asset_id
- source_type: HTTP_API / FILE / JDBC / GROUP_WAREHOUSE
- data_address_type: HttpData / GroupWarehouse
- endpoint
- base_url
- query_template_id
- query_params
- node_did
- transfer_type
- file_name
- media_type
- auth_type
- secret_ref
- enabled
- created_at
- updated_at
```

安全要求：

1. 数据库密码、API Token、对象存储密钥不要明文存在企业协同空间。
2. 企业系统只保存 `secretRef`。
3. 真实密钥放在密钥管理系统、环境变量、Vault、KMS 或 Connector 安全配置中。
4. 前端展示时必须脱敏。
5. 审计日志只记录配置摘要，不记录密钥。

发布到 EDC 时，应由企业系统把数据源配置组装成：

```java
new TdsTypedSpaceClient.AssetDataAddress(
        sourceConfig.dataAddressType(),
        sourceConfig.endpoint(),
        sourceConfig.baseUrl(),
        sourceConfig.queryTemplateId(),
        sourceConfig.queryParams(),
        sourceConfig.nodeDid(),
        sourceConfig.transferType(),
        sourceConfig.fileName(),
        sourceConfig.mediaType())
```

## 10. 安全边界规则

后续实现必须遵守这些规则：

1. Consumer 只能通过 DSP Catalog 看公开目录，不允许访问 Provider Management API。
2. Provider Management API 只能由 Provider 内部系统、运维系统或受控后台调用。
3. `AssetDataAddress` 只能用于 Provider 内部传输执行，不应返回给 Consumer。
4. 不要把真实取数地址拼进 `description`、`properties`、`distribution` 或资产详情公开字段。
5. 不要把数据库地址、SQL、Token、对象存储路径写进 Catalog。
6. `distribution.accessService.endpointUrl` 不得指向内部真实数据源。
7. 合同协商成功不代表 Consumer 获得 Provider 原始数据源地址，只代表获得按合同约束进行传输或访问的权利。
8. 传输阶段必须写合同号、传输号、申请单号、资产号、参与方、时间、状态和审计记录。
9. 对于订阅类资产，订阅回调地址属于 Consumer 接收侧配置，不是 Provider 原始数据源地址。
10. 对于样例数据，可以单独提供公开样例文件或样例 API，但不要复用生产数据源地址。

## 11. 正确理解方式

可以把整个流程理解成：

```text
企业系统：
  管资产说明、发布审批、申请审批、业务材料、执行记录、结算和审计

EDC Catalog：
  让对方发现资产、查看策略和选择合同报价

EDC Control Plane：
  管资产、策略、合同协商和传输状态机

EDC Data Plane：
  按 Provider 内部 AssetDataAddress 取数并传输

Provider 真实数据源：
  保存原始数据，不直接暴露给 Consumer

Consumer：
  只通过 Catalog、合同、传输和订阅回调拿到被授权的数据结果
```

最终原则：

**Catalog 负责“能不能发现”，Contract 负责“能不能用”，Transfer 负责“怎么交付”，`AssetDataAddress` 负责“Provider 内部从哪取数”。**

