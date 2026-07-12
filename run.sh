#!/bin/bash
# RocketMQ Manager 启动脚本 (JDK 8)
# JDK 8 自带 JavaFX 8 (jre/lib/ext/jfxrt.jar)，无需 module path

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAVA="/Library/Java/JavaVirtualMachines/jdk1.8.0_202.jdk/Contents/Home/bin/java"

# 构建 classpath — 应用 jar + lib 目录所有依赖
CP="$SCRIPT_DIR/rocketmq-manager.jar"
for f in "$SCRIPT_DIR"/lib/*.jar; do
    [ -f "$f" ] && CP="$CP:$f"
done

exec "$JAVA" -cp "$CP" com.rocketmq.manager.App
