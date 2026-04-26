#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
cd "${ROOT_DIR}"

# 设置输出颜色
GREEN='\033[0;32m'
NC='\033[0m' # No Color

echo -e "${GREEN}===========================================${NC}"
echo -e "${GREEN}  正在部署 可信数据空间 (TDS) 节点系统     ${NC}"
echo -e "${GREEN}===========================================${NC}"

echo "[1/4] 初始化并拉起底座 FISCO BCOS 联盟链网络..."
bash "${ROOT_DIR}/infra/blockchain/start_network.sh"

echo "[2/4] 检测本地环境支持并开始打包镜像..."
docker-compose build

echo "[3/4] 正在启动前后端服务容器组..."
docker-compose up -d

echo "[4/4] 检查容器状态..."
docker-compose ps

echo -e "${GREEN}===========================================${NC}"
echo -e "${GREEN}  部署成功！连接器与业务面板已启动完毕     ${NC}"
echo -e "${GREEN}  - 业务可视化面板 : http://127.0.0.1:8080 ${NC}"
echo -e "${GREEN}  - 端 API 调用入口: http://127.0.0.1:8181/api ${NC}"
echo -e "${GREEN}===========================================${NC}"
