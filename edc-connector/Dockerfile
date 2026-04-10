# Step 1: 编译层
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# 复制总的 POM 并解决依赖，加快二次构建缓存
COPY pom.xml .
COPY launchers launchers
COPY extensions extensions
# 编译整个连接器，通过 shade-plugin 制取单个 Fat Jar
RUN mvn clean package -DskipTests -B

# Step 2: 运行环境层
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends libstdc++6 \
    && rm -rf /var/lib/apt/lists/*

# 从编译层获取组装好的应用 jar
COPY --from=build /app/launchers/connector/target/connector-1.0.0-SNAPSHOT.jar app.jar
# 配置复制
COPY launchers/connector/config.properties config.properties
COPY launchers/connector/conf conf

EXPOSE 8181

# 通过 EDC 的文件挂载参数指定 properties 启动
ENTRYPOINT ["java", "-Dedc.fs.config=config.properties", "-jar", "app.jar"]
