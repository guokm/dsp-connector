# 发布构建脚本

用于在 Linux 构建机、Linux CI runner 或发布机上构建 `linux/amd64` 镜像、推送私服，并生成生产部署包。

## 脚本

| 脚本 | 用途 |
| --- | --- |
| `push-images-to-registry.sh` | 构建服务镜像、同步基础镜像、推送到通用私服、生成 `build/private-registry-images.env` |
| `push-images-to-acr.sh` | 阿里云 ACR 兼容入口，转调 `push-images-to-registry.sh` |
| `package-production-deploy.sh` | 生成 `build/tds-production-deploy-package.tar.gz` |

## 标准发布

通用私服：

```bash
PRIVATE_REGISTRY=registry.example.com \
PRIVATE_NAMESPACE=tds \
PRIVATE_REGISTRY_USERNAME=<username> \
PRIVATE_REGISTRY_PASSWORD=<password> \
TARGET_PLATFORM=linux/amd64 \
bash scripts/release/push-images-to-registry.sh

bash scripts/release/package-production-deploy.sh
```

阿里云 ACR：

```bash
ACR_REGISTRY=crpi-xxx.cn-beijing.personal.cr.aliyuncs.com \
ACR_NAMESPACE=tds0411 \
ACR_USERNAME=<username> \
ACR_PASSWORD=<password> \
TARGET_PLATFORM=linux/amd64 \
bash scripts/release/push-images-to-acr.sh

bash scripts/release/package-production-deploy.sh
```

## 注意

1. 生产应用镜像默认固定 tag 为 `prod`，后续发版覆盖推送同一个 tag；如确需灰度 tag，可显式设置 `IMAGE_TAG=<tag>`。
2. 生产镜像默认要求在 Linux 上构建和推送，目标平台为 `linux/amd64`。
3. `build/private-registry-images.env` 会被打包脚本自动带入生产部署包。
4. 实验性非 Linux dry-run 需要显式设置 `ALLOW_NON_LINUX_IMAGE_PUSH=1`，生产不建议使用。
