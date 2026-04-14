# TDS 业务系统 SDK 模块档案

## 模块定位
为外部业务系统提供一个轻量 Java SDK，统一通过 TDS Management API 与数据空间交互。

## 当前能力
- 统一封装 `x-api-key`、超时、JSON 序列化与错误处理
- 输入支持 `String JSON`、`Map`、`JsonNode`
- 输出统一返回 `JsonNode`
- 已形成面向业务系统的推荐高阶接口：`registerDid`、`publishDataOffering`、`listAssets/getAsset`、`startDataExchange`、`getExchangeStatus`
- 已新增节点发现能力：`discoverNode`、`listNodes`、`syncNodes`、`resolveNodeAddressByDid`
- 仍保留钱包建档、钱包 DID 充值、业务补录、资产发布、目录拉取、谈判和传输发起等原子方法，便于联调与高级场景拆步控制
- `startDataExchange` 现支持“目录可选、自动轮询谈判、自动回填 contractAgreementId、可选业务补录”的完整交换发起流程
- 目录、谈判、传输与完整交换流程现在支持只传 DID，SDK 会自动调用 `/tds/nodes/discover` 解析协议地址，不要求业务侧额外维护 DSP 地址表
- 新加入节点可以先调用 `/tds/nodes/sync` 批量同步链上已注册 DID，再进入业务对接流程
- 已新增 `TdsTypedSpaceClient`，将 `/tds/*` 与关键 `/v3/*` 接口全部包装成强类型请求/响应对象，适合业务系统正式集成
- `TdsTypedSpaceClient` 的公共业务字段现已收口为 concrete object；只在 `ListResult.raw`、`OperationResult.raw` 等排障视图中保留原始 JSON
- 模板接口 `getPolicyTemplate`、`getContractDefinitionTemplate` 现也已改为强类型对象 `PolicyTemplateResponse`、`ContractDefinitionTemplateResponse`
- 资产、策略、合同定义、目录、谈判、传输、交换状态、数仓模板等嵌套结构现已细化为 `AssetProperties`、`AssetDataAddress`、`Policy`、`AssetSelectorCriterion`、`CatalogDataset`、`NegotiationProgress`、`TransferPrivateProperties` 等对象模型
- `src/test/java/org/tds/sdk` 下已提供治理、钱包、资源、交换、模板五大类可执行示例测试；`docs/V1.0/tds-business-sdk接口对象与测试示例.md` 已按接口逐项列出请求对象、响应对象和测试方法映射
- 示例测试和 typed client 公共方法现均已补充注释，业务对接时可直接把测试类当作对象调用样例

## 维护要求
- 如果后续新增 `/tds/*` 或关键 `/v3/*` 对外业务接口，优先同步补充到本模块
- 如果改动鉴权头、超时模型或 Management API 入口，必须更新本文件和 `README.md`
- 如果变更完整业务流程的入参结构，必须同步更新 `README.md` 中的 JSON 示例
- 如果新增 typed client 方法或对象模型，必须同步更新 `docs/V1.0/tds-business-sdk接口对象与测试示例.md` 与对应 `*ExamplesTest`
