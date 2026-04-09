# 基础镜像
FROM openjdk:17.0.1-jdk-slim

# 作者信息（可选）
LABEL author="mtroom-system"

# 工作目录
WORKDIR /app

# 复制jar包
COPY target/*.jar app.jar

# 暴露端口
EXPOSE 8080

# 启动命令
ENTRYPOINT ["java","-jar","/app/app.jar"]