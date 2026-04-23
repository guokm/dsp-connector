# TDS 数据市场平台

`apps/market` 是 V3.0 数据市场平台落地应用，包含后端和前端两个项目。

## 1. 功能范围

当前版本提供：

1. 平台账号与代表身份上下文。
2. 入驻企业与组织管理。
3. Connector 注册中心、健康检查、VC 签发、Catalog 同步。
4. 多 Connector 资产市场目录。
5. 市场订单、审批、STS、交换编排和账单。
6. 可信身份 VC / STS 页面。
7. 审计中心。

## 2. 启动

后端：

```bash
bash apps/market/scripts/start-backend.sh
```

前端：

```bash
bash apps/market/scripts/start-frontend.sh
```

默认地址：

```text
后端：http://localhost:8097
前端：http://localhost:3001
Swagger：http://localhost:8097/swagger-ui.html
```

## 3. 校验

```bash
bash apps/market/scripts/verify.sh
```

校验内容：

1. 后端 Maven 测试。
2. 前端 Next.js 构建。

## 4. 容器镜像

后端镜像需要先打包 jar：

```bash
cd apps/market/backend
mvn -DskipTests package
docker build -t tds-market-backend:local .
```

前端镜像：

```bash
cd apps/market/frontend
docker build -t tds-market-frontend:local .
```

## 5. 后续生产化

当前后端使用内存仓库，适合演示和联调。生产化时建议补齐：

1. MySQL 表结构和 MyBatis / MyBatis-Plus repository。
2. Redis 会话和幂等。
3. 平台统一账号真实认证。
4. identity-service VC / STS 真实调用。
5. wallet-service 账单与分账真实调用。
6. Connector management client registry。
