# FISCO BCOS 测试网络辅助脚本区

在这里我们将准备包含网络一键搭建指令的相关运维脚本。

## 下载建链控制台 (build_chain) 步骤
如果要测试本地单机模拟的多节点 FISCO BCOS 环境，请参阅官方标准操作：

```bash
# 获取建链脚本
curl -#LO https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.5.0/build_chain.sh && chmod u+x build_chain.sh

# 在本地快速建立群组 (例如 4 节点)
bash build_chain.sh -l 127.0.0.1:4 -p 30300,20200,8545

# 启动各节点
bash nodes/127.0.0.1/start_all.sh
```

使用 **WeBASE** 或者 FISCO BCOS Java/Console 控制台即可编译部署本项目在 `../solidity/contracts/` 下的合约。
