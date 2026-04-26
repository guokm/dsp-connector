# build_chain_ops 目录说明

这个目录现在不再承载运行时链数据。

## 当前定位

1. 保留一份官方 `build_chain` 使用背景说明
2. 作为历史参考目录存在
3. 不再放置本地联调链的 `nodes/`、二进制、备份或下载产物

## 为什么做这次调整

之前本地联调链直接在这个目录下生成：

1. `build_chain.sh`
2. `nodes/`
3. `nodes.failed.*`
4. `nodes.badca.*`
5. 临时下载的二进制和压缩包

这会带来两个问题：

1. 仓库目录越来越脏，不利于交付和审计
2. 运行残留和模板文件混在一起，容易让团队误以为这些文件要跟源码一起维护

## 现在的运行时位置

本地 `infra/blockchain/start_network.sh` 已改为把运行时文件放到：

`infra/blockchain/.local-chain-runtime/`

其中包括：

1. 下载的 `build_chain.sh`
2. 生成的 `nodes/`
3. 根目录级备份 `nodes.root.backup.*`
4. 本地联调链日志

这些文件都不会再落到 `build_chain_ops` 里。

## 如果要手工研究官方 build_chain

可以直接参考官方思路：

```bash
curl -#LO https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.5.0/build_chain.sh
chmod u+x build_chain.sh
bash build_chain.sh -l 127.0.0.1:4 -p 30300,20200,8545
```

但在本项目里，建议统一使用：

```bash
bash infra/blockchain/start_network.sh
```

或者：

```bash
bash scripts/blockchain/blockchain-mode.sh on
```

这样可以同时保证：

1. 链节点目录落到独立运行区
2. 证书和交易账户同步到 Connector
3. 后续部署脚本与文档口径一致
