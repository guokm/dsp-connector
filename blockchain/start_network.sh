#!/bin/bash
set -e

# 进入 blockchain/build_chain_ops 工作目录
cd "$(dirname "$0")/build_chain_ops"

echo "=========================================="
echo "    FISCO BCOS 底层联盟链网络初始化       "
echo "=========================================="

# 1. 检查并下载建链工具 build_chain.sh
if [ ! -f "build_chain.sh" ]; then
    echo "⬇️ 正在下载 FISCO BCOS 建链脚本..."
    # 使用国内 Gitee 镜像加速下载
    curl -#LO https://gitee.com/FISCO-BCOS/FISCO-BCOS/releases/download/v3.5.0/build_chain.sh
    chmod u+x build_chain.sh
fi

# 2. 生成本地 4 节点网络架构
if [ ! -d "nodes/127.0.0.1" ]; then
    echo "⛓️ 正在生成本地单环境 4 节点联盟链架构..."
    # -l: 指定 IP 与节点数
    # -p: P2P端口, RPC端口, Channel端口起始 (旧版规范，v3.x 兼容)
    # -e: 如果不用底层直接起，此处省略让脚本默认下载二进制或使用 Docker
    bash build_chain.sh -l 127.0.0.1:4 -p 30300,20200,8545
fi

# 3. 启动节点网络
echo "🚀 启动底层联盟链节点..."
bash nodes/127.0.0.1/start_all.sh

echo "=========================================="
echo " 底层联盟链 (FISCO BCOS) 网络已拉起完成！  "
echo " 各节点 RPC 端口位于 127.0.0.1:20200 ~ 20203"
echo "=========================================="
