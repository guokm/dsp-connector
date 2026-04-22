# 联盟链独立部署包

这个目录用于“联盟链部署”和“业务应用部署”分离的场景。

目标是：

1. 不需要上传整个项目源码
2. 业务服务器只上传 `deploy-package`
3. 链服务器单独上传当前 `chain-deploy-package`
4. 链部署完成后，只把证书、RPC 地址、合约地址回填给业务部署包

## 目录说明

1. `deploy-local-chain.sh`
   跨环境通用的单机 FISCO BCOS 本地链部署脚本
2. `deploy-centos7-chain.sh`
   CentOS7 测试服务器包装脚本，包含主机预检与部署入口
3. `chain.env.example`
   链部署环境模板
4. `build/contracts/`
   预编译合约产物
5. `CentOS7联盟链部署命令清单.md`
   从零到可用的服务器执行步骤

## 当前口径

1. 单机默认 `1` 节点
2. 如果只是本机联调或试点，`1` 节点就够
3. 如果要模拟“联盟链多节点”，可把 `FISCO_NODE_COUNT` 改成 `4`
4. 如果是真实生产联盟链，建议由独立链环境提供，不建议拿单机多进程当正式联盟链
5. 当前包用于“创建一条新链”，不是“让新机构加入已有链”的入链包

## 使用步骤

1. 上传整个 `chain-deploy-package` 到链服务器，例如 `/opt/tds/chain-deploy-package`
2. 复制 `chain.env.example` 为 `chain.env`
3. 按实际情况修改 `chain.env`
4. 执行：

```bash
cd /opt/tds/chain-deploy-package
cp chain.env.example chain.env
vi chain.env

bash deploy-centos7-chain.sh deploy
```

## 执行结果

脚本成功后会产出：

1. `output/certs/`
   包含 `ca.crt`、`sdk.crt`、`sdk.key`、`chain-account.pem`
2. `output/.env.blockchain.local`
   包含合约地址、链账户地址和链开关

## 接下来怎么给业务部署包用

把以下内容复制到业务部署包：

1. `output/certs/*` -> `deploy-package/conf/certs/`
2. `output/.env.blockchain.local` 里的值 -> 回填到 `deploy-package/.env`

重点是这些参数：

1. `TDS_BLOCKCHAIN_RPC_NODE`
2. `TDS_BLOCKCHAIN_GROUP`
3. `TDS_DID_CONTRACT_REGISTRY_ADDRESS`
4. `TDS_BLOCKCHAIN_CONTRACT_NOTARY_ADDRESS`
5. `TDS_BLOCKCHAIN_CONTRACT_TOKEN_ADDRESS`
6. `TDS_BLOCKCHAIN_CONTRACT_WALLET_SETTLEMENT_ADDRESS`
7. `TDS_WALLET_SETTLEMENT_CONTRACT_ADDRESS`
8. `TDS_WALLET_TOKEN_CONTRACT_ADDRESS`
9. `TDS_CHAIN_ACCOUNT_ADDRESS`

## 说明

1. 这里的“独立链部署包”是为了避免上传整个项目源码
2. 它仍然是“单机本地链工具包”，适合演示、联调、试点
3. 如果你们有正式联盟链环境，业务部署不需要用这个包，直接接入外部链即可
4. 如果别的机构要加入已经存在的联盟链，不能直接用本包重新建链，需要走“机构申请、联盟管理员审批、节点证书发放、节点启动、`addObserver`/`addSealer` 准入、业务接入”流程

完整口径见 [联盟链从0到1搭建与机构入链说明](/Users/guokemeng/own/code/dsp-connector/docs/current/联盟链从0到1搭建与机构入链说明.md)。

如果你们是 CentOS7 测试服务器，推荐先执行：

```bash
bash deploy-centos7-chain.sh prepare-host
bash deploy-centos7-chain.sh deploy
```

如果你要按服务器命令一步步执行，直接看 [CentOS7联盟链部署命令清单.md](/Users/guokemeng/own/code/dsp-connector/docs/current/chain-deploy-package/CentOS7联盟链部署命令清单.md)。
