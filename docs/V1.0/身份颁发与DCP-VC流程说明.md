# 身份颁发与 DCP/VC 流程说明

> 更新时间：2026-04-15  
> 适用范围：`identity-service`、`edc-connector` 身份集成、业务系统对接、生产身份治理设计

## 1. 为什么这个模块必须有

Eclipse EDC 在生产口径下，协议身份并不是“随便给一个 participantId 就算可信”。

从官方源码看，DCP 和 VC 至少承担 3 件事：

1. `participantId` 应来自可信凭证里的 `credentialSubject.id`
2. 对端身份不是只看一个字符串，而是看“谁签发、签发给谁、带了哪些身份属性”
3. 策略引擎里的主体属性，应该来自受信身份链路，而不是页面临时填写

对应的官方源码入口主要有：

1. `DefaultDcpParticipantIdExtractionFunction`
2. `DcpIdentityService`
3. `ParticipantAgentContextMapper`
4. `TrustedIssuerConfigurationExtension`

这意味着：

1. `industry` 这类业务属性，不适合继续塞在 DID 字符串里
2. DID 更适合做“身份锚点”和“解析入口”
3. 具体可校验的身份字段，应由统一的身份颁发模块签发

## 2. 当前 TDS 的落地设计

这次在钱包服务之外，新增了一个独立的 `identity-service`，定位和钱包服务一致：

1. 它是一个独立 Spring Boot 3.4.7 + JDK 21 服务
2. 它有自己的 MySQL 数据库 `tds_identity`
3. Connector 不再自己扛所有身份主档逻辑，而是通过 `IdentityServiceClient` 去调用它

当前身份发行增加了一个关键开关：

1. `TDS_IDENTITY_ANCHOR_ON_CHAIN=false`
   说明身份主档和凭证只落在 `identity-service`
2. `TDS_IDENTITY_ANCHOR_ON_CHAIN=true`
   说明身份主档和凭证快照会被锚定到链上 DID 文档
3. Connector 侧会根据同名配置 `tds.identity.issuer.anchor-on-chain` 决定身份校验来源：
   - 关：优先调用 `identity-service`
   - 开：优先读取链上 DID 文档里的身份字段与凭证快照

当前身份体系被拆成 3 层：

### 2.0 身份主档和签发凭证是什么关系

这两个对象不是重复关系，而是“长期主档 + 阶段性可信快照”的关系。

#### 身份主档 `identity_profile`

它是长期档案，解决的是“这个主体是谁”。

主档里存的是：

1. `identityId`
2. `participantId`
3. `did`
4. `displayName`
5. `organizationId / organizationName`
6. `identityType`
7. `identityFields`
8. 标准化后的 `credentialSubject` 快照

它适合承载会被更新的主数据，比如：

1. `industry`
2. `memberLevel`
3. `role`
4. `region`
5. `serviceEndpoint`

#### 签发凭证 `identity_credential_record`

它是某一时刻对主档的“签发结果”和“可验证快照”。

凭证里存的是：

1. 关联的 `identityId / participantId / did`
2. `credentialType / vcFormat`
3. `credentialStatus`
4. `subject_json`
5. `credential_json`
6. `credentialHash`
7. `issuedAt / expirationDate / revokedAt`

也就是说：

1. 一个主档可以对应多张凭证
2. 凭证是按时间演进的
3. 当前运行时真正做严格校验时，通常只看“最新有效凭证”
4. 主档变更后，推荐重新签发一张新凭证，并把旧凭证撤销或失效

#### 实际用法

标准顺序是：

1. 先创建或更新主档
2. 再签发凭证
3. Connector 在策略、谈判、传输前校验：
   - 主档是否存在且 `ACTIVE`
   - 是否存在最新有效凭证

如果开了链上锚定：

1. 主档和凭证仍由 `identity-service` 管理
2. 但会把主档摘要和凭证摘要同步锚进 DID 文档
3. `blockchain-identity` 会优先从链上 DID 文档读取

### 2.1 DID 层

负责：

1. 注册 DID
2. 解析 DID
3. 确认 DID 是否 active

当前仍由 Connector 内部的 `DidService` 完成，链开时走 FISCO BCOS，链关时走 `did_cache`。

### 2.2 身份主档层

负责：

1. 维护 `identityId / participantId / did / organization / identityType`
2. 维护业务身份字段 `identityFields`
3. 形成标准化 `credentialSubject` 快照

这里的核心思想是：

1. `industry`
2. `memberLevel`
3. `organizationId`
4. `region`
5. `role`

这类字段以后都归 `identityFields` 管，不再要求写进 DID。

### 2.3 身份凭证层

负责：

1. 签发 VC 载荷
2. 保存签发时的身份字段快照
3. 保存 `credentialHash`
4. 支持撤销

### 2.4 链上锚定层

当 `TDS_IDENTITY_ANCHOR_ON_CHAIN=true` 时，`identity-service` 会把以下身份摘要写回 DID 文档：

1. `participantId`
2. `displayName`
3. `organizationId`
4. `organizationName`
5. `identityType`
6. `issuerDid`
7. `identityStatus`
8. `credentialId`
9. `credentialType`
10. `credentialStatus`
11. `credentialHash`
12. `credentialIssuedAt`
13. `identityFields`

这样链上 DID 文档不再只是“谁是谁”，而是变成“这是谁、由谁签发、当前凭证摘要是什么”的可信入口。

当前版本已经有：

1. 签发
2. 查询
3. 查询最新有效凭证
4. 撤销

它现在是“生产前置版”的身份签发底座：

1. 已具备身份主档和凭证台账
2. 已具备 Connector 侧强校验入口
3. 已预留官方 DCP / Trusted Issuer 配置位

## 3. 当前新增了哪些运行时流程

这次不只是加了服务，还把身份相关的主流程补录到 Connector 里了。

### 3.1 本地节点启动时自动补身份主档

`BlockchainIdentityExtension` 在本地 DID 就绪后，会自动做两件事：

1. 向 `identity-service` 写入本节点身份主档
2. 按配置决定是否自动签发首张 `TdsConnectorIdentityCredential`

这一步的作用是：

1. Provider / Consumer 不需要手工先建一条基础身份
2. 页面和 SDK 拿到的身份页初始就是有数据的

### 3.2 DID 注册时同步补录身份主档

调用 `POST /tds/dids` 注册 DID 时，现在可以一起传：

1. `participantId`
2. `displayName`
3. `organizationId`
4. `organizationName`
5. `identityType`
6. `identityFields`
7. `issueCredential`

这样 DID 注册和身份初始化就不再是两条割裂流程。

### 3.3 策略从 `consumerIndustry` 升级为 `identityField`

策略模板和策略执行扩展现在推荐统一用：

1. `identityField`

格式是：

```text
field=value
```

例如：

1. `industry=finance`
2. `memberLevel=gold`
3. `organizationId=org-bank-a`

这样策略不再只会校验行业，后续也能扩展到任意身份字段。

### 3.4 合同谈判支持“强身份校验”

`NegotiationAnchorListener` 现在新增了严格模式：

1. 严格 DID 校验
2. 严格身份主档校验
3. 严格有效凭证校验

打开 `tds.identity.negotiation.strict-identity=true` 后，谈判请求阶段会强校验：

1. 对端是否存在身份主档
2. 主档是否 `ACTIVE`
3. 对端是否存在最新有效身份凭证

校验不过就直接拒绝谈判，不再只是打 warning。

### 3.6 DID 注册时的身份补录强校验

`POST /tds/dids` 现在除了注册 DID，还会尝试：

1. 调用 `identity-service` 补身份主档
2. 如果请求里 `issueCredential=true`，再补签一张默认凭证

新增配置：

```text
tds.identity.bootstrap.strict=true
```

含义：

1. `false`
   DID 注册成功后，即使身份主档或凭证补录失败，也会返回成功，但响应里会明确标出 `identityBootstrap` 失败详情
2. `true`
   DID 注册接口会把身份补录当成必达步骤；如果补主档或签发凭证失败，会直接返回错误状态，避免把“只有 DID、没有身份”的半成品继续交给业务

同一个开关也作用于本地节点启动时的默认身份 bootstrap。

### 3.5 身份校验来源切换

现在身份校验已经不是固定只看 `identity-service` 了，而是两种模式：

#### 模式 A：服务模式

开关：

```text
TDS_IDENTITY_ANCHOR_ON_CHAIN=false
tds.identity.issuer.anchor-on-chain=false
```

行为：

1. `identity-service` 保存主档和 VC
2. Connector 策略校验与谈判强校验从 `identity-service` 取身份字段
3. 适合开发联调和链关闭场景

#### 模式 B：链上模式

开关：

```text
TDS_IDENTITY_ANCHOR_ON_CHAIN=true
tds.identity.issuer.anchor-on-chain=true
```

行为：

1. `identity-service` 仍负责签发，但会把身份摘要锚定进 DID 文档
2. Connector 策略校验与谈判强校验优先从链上 DID 文档读取
3. 如果 DID 没有锚定身份快照，严格校验会直接失败
4. 适合生产可信身份口径

## 4. 当前接口口径

### 4.1 identity-service 原生接口

基础前缀：

```text
http://localhost:8092/api/identity
```

核心接口：

1. `GET /status`
2. `POST /profiles`
3. `GET /profiles`
4. `GET /profiles/{identityId}`
5. `GET /profiles/by-did/{did}`
6. `GET /profiles/by-participant/{participantId}`
7. `POST /credentials/issue`
8. `GET /credentials`
9. `GET /credentials/{credentialId}`
10. `GET /credentials/latest-active`
11. `POST /credentials/{credentialId}/revoke`

`GET /status` 现在额外会返回：

1. `chainEnabled`
2. `chainReady`
3. `anchorOnChain`
4. `chainSourceMode`
5. `didRegistryAddress`
6. `lastError`

### 4.2 Connector 代理接口

基础前缀：

```text
http://localhost:8182/api/management/tds/identity
```

目前已经补齐：

1. `GET /status`
2. `POST /profiles`
3. `GET /profiles`
4. `GET /profiles/{identityId}`
5. `GET /profiles/by-did/{did}`
6. `GET /profiles/by-participant/{participantId}`
7. `POST /credentials/issue`
8. `GET /credentials`
9. `GET /credentials/{credentialId}`
10. `GET /credentials/latest-active`
11. `POST /credentials/{credentialId}/revoke`

这层的意义是：

1. 业务系统只连 Connector 管理口也能完成身份治理
2. 前端可以沿用同一套 `/tds/*` 管理代理风格

## 5. 数据库存储

身份服务单独落在 `tds_identity`：

### 5.1 `identity_profile`

存：

1. `identityId`
2. `participantId`
3. `did`
4. `displayName`
5. `organizationId`
6. `organizationName`
7. `identityType`
8. `serviceEndpoint`
9. `issuerDid`
10. `identity_fields_json`
11. `credential_subject_json`
12. `status`

### 5.2 `identity_credential_record`

存：

1. `credentialId`
2. `identityId`
3. `participantId`
4. `did`
5. `issuerDid`
6. `issuerName`
7. `credentialType`
8. `vcFormat`
9. `credentialStatus`
10. `identity_fields_json`
11. `subject_json`
12. `credential_json`
13. `credential_hash`
14. `issuedAt`
15. `expirationDate`
16. `revokedAt`
17. `revocationReason`

## 5.3 上链后身份事实落在哪里

当身份上链开关开启时：

1. 全量身份主档与凭证仍保存在 `tds_identity`
2. 可信校验入口切到链上 DID 文档
3. `did_cache.document_json` 会缓存完整 DID 文档快照，便于关链回退和本地排障

换句话说：

1. `tds_identity` 是发行台账
2. `DIDRegistry` 是可信校验入口
3. `did_cache` 是链上 DID 的本地镜像缓存

## 6. 当前与官方 DCP 的关系

当前已经补到“可生产化接入的基础底座”，但还不是“完整上线版 DCP STS 平台”。

### 6.1 已经补上的

1. 独立身份颁发服务
2. 身份主档
3. VC 载荷签发与撤销
4. Connector 侧可信身份查询客户端
5. 策略身份字段校验入口
6. 谈判阶段强身份校验入口
7. Trusted Issuer / DCP 相关配置位

### 6.2 当前仍属于“生产前置版”的部分

1. 还没有把 `identity-service` 做成完整 OAuth2 / STS 令牌签发器
2. 当前 `credential_json` 是标准 VC 载荷快照，不是正式外部 CA / STS 签名服务
3. `tds.identity.protocol.mode` 默认仍可跑 `iam-mock`，便于本地联调

### 6.3 生产切换建议

生产建议这样走：

1. `identity-service` 继续作为企业内部身份主档和 VC 签发中心
2. 再把它前面挂正式 IAM / STS
3. Connector 的协议身份从 `iam-mock` 切到 `dcp`
4. `trusted issuer` 显式配置成企业信任链
5. 谈判严格身份校验打开

## 7. 典型业务流程

### 7.1 Provider / Consumer 节点初始化

1. 节点启动
2. 本地 DID 注册或恢复
3. 自动向 `identity-service` 写入身份主档
4. 自动签发默认 Connector 身份凭证

### 7.2 运维新增一个机构身份

1. 调 `POST /tds/identity/profiles`
2. 填 `participantId / did / organization / identityType / identityFields`
3. 调 `POST /tds/identity/credentials/issue`
4. 得到该身份的 VC 记录

### 7.3 用身份字段做资产准入

1. 在策略里配置 `identityField=industry=finance`
2. Consumer 拉目录
3. 进入策略评估
4. Connector 从身份服务读取对端身份字段
5. 满足才继续目录、谈判、传输

### 7.4 谈判阶段强校验

1. 收到谈判请求
2. 先校验 DID active
3. 再校验身份主档 ACTIVE
4. 再校验最新有效凭证存在
5. 不通过则拒绝

## 8. 对业务系统的建议

业务系统接入时，推荐遵循下面的顺序：

1. 先创建身份主档
2. 再签发凭证
3. 再创建策略
4. 再做资产发布和交换

不要再依赖“在 DID 里约定某个字符串就代表金融行业”这种做法，因为那会让：

1. 策略不可扩展
2. 身份撤销困难
3. 业务属性无法版本化

## 9. 当前最值得继续完善的点

虽然这次已经把底座补齐到能跑、能管、能查、能拦，但如果继续往生产走，我建议优先做 3 件事：

1. 把 `identity-service` 前置成正式 STS / OAuth2 issuer
2. 把 `iam-mock` 的默认联调模式切成测试环境默认 `dcp`
3. 把合作方的 `trusted issuer` 清单做成数据库化和页面化管理
