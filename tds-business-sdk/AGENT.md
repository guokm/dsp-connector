# TDS 业务系统 SDK 模块档案

## 模块定位
为外部业务系统提供一个轻量 Java SDK，统一通过 TDS Management API 与数据空间交互。

## 当前能力
- 统一封装 `x-api-key`、超时、JSON 序列化与错误处理
- 输入支持 `String JSON`、`Map`、`JsonNode`
- 输出统一返回 `JsonNode`
- 已形成面向业务系统的推荐高阶接口：`registerDid`、`publishDataOffering`、`listAssets/getAsset`、`startDataExchange`、`getExchangeStatus`
- 仍保留钱包建档、钱包 DID 充值、业务补录、资产发布、目录拉取、谈判和传输发起等原子方法，便于联调与高级场景拆步控制
- `startDataExchange` 现支持“目录可选、自动轮询谈判、自动回填 contractAgreementId、可选业务补录”的完整交换发起流程

## 维护要求
- 如果后续新增 `/tds/*` 或关键 `/v3/*` 对外业务接口，优先同步补充到本模块
- 如果改动鉴权头、超时模型或 Management API 入口，必须更新本文件和 `README.md`
- 如果变更完整业务流程的入参结构，必须同步更新 `README.md` 中的 JSON 示例
