#!/bin/bash
set -e

# JDK 17 (Homebrew, ARM64 原生)
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
JAVAC="$JAVA_HOME/bin/javac"
JAR="$JAVA_HOME/bin/jar"

LIBDIR="lib"
CLASSDIR="classes"
JARFILE="rocketmq-manager.jar"

# 下载依赖 JAR（如果不存在）
mkdir -p "$LIBDIR"
download_jar() {
    local name=$1
    local url=$2
    if [ ! -f "$LIBDIR/$name" ] || [ $(stat -f%z "$LIBDIR/$name" 2>/dev/null || echo 0) -lt 1000 ]; then
        echo "下载 $name ..."
        curl -sL --max-time 60 -o "$LIBDIR/$name" "$url"
    else
        echo "$name 已存在"
    fi
}

# RocketMQ 依赖
download_jar rocketmq-tools-4.9.3.jar    "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-tools/4.9.3/rocketmq-tools-4.9.3.jar"
download_jar rocketmq-client-4.9.3.jar   "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-client/4.9.3/rocketmq-client-4.9.3.jar"
download_jar rocketmq-common-4.9.3.jar   "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-common/4.9.3/rocketmq-common-4.9.3.jar"
download_jar rocketmq-remoting-4.9.3.jar "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-remoting/4.9.3/rocketmq-remoting-4.9.3.jar"
download_jar rocketmq-srvutil-4.9.3.jar  "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-srvutil/4.9.3/rocketmq-srvutil-4.9.3.jar"
download_jar rocketmq-store-4.9.3.jar    "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-store/4.9.3/rocketmq-store-4.9.3.jar"
download_jar rocketmq-filter-4.9.3.jar   "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-filter/4.9.3/rocketmq-filter-4.9.3.jar"
download_jar rocketmq-acl-4.9.3.jar      "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-acl/4.9.3/rocketmq-acl-4.9.3.jar"
download_jar rocketmq-logging-4.9.3.jar  "https://repo1.maven.org/maven2/org/apache/rocketmq/rocketmq-logging/4.9.3/rocketmq-logging-4.9.3.jar"
download_jar fastjson-1.2.83.jar         "https://repo1.maven.org/maven2/com/alibaba/fastjson/1.2.83/fastjson-1.2.83.jar"
download_jar netty-all-4.1.65.Final.jar  "https://repo1.maven.org/maven2/io/netty/netty-all/4.1.65.Final/netty-all-4.1.65.Final.jar"
download_jar commons-lang3-3.12.0.jar    "https://repo1.maven.org/maven2/org/apache/commons/commons-lang3/3.12.0/commons-lang3-3.12.0.jar"
download_jar commons-codec-1.15.jar      "https://repo1.maven.org/maven2/commons-codec/commons-codec/1.15/commons-codec-1.15.jar"
download_jar commons-cli-1.4.jar         "https://repo1.maven.org/maven2/commons-cli/commons-cli/1.4/commons-cli-1.4.jar"
download_jar guava-30.1.1-jre.jar        "https://repo1.maven.org/maven2/com/google/guava/guava/30.1.1-jre/guava-30.1.1-jre.jar"
download_jar gson-2.8.6.jar             "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.8.6/gson-2.8.6.jar"
download_jar annotations-13.0.jar       "https://repo1.maven.org/maven2/org/jetbrains/annotations/13.0/annotations-13.0.jar"
download_jar slf4j-api-1.7.30.jar       "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/1.7.30/slf4j-api-1.7.30.jar"
download_jar logback-classic-1.2.9.jar  "https://repo1.maven.org/maven2/ch/qos/logback/logback-classic/1.2.9/logback-classic-1.2.9.jar"
download_jar logback-core-1.2.9.jar     "https://repo1.maven.org/maven2/ch/qos/logback/logback-core/1.2.9/logback-core-1.2.9.jar"

# 构建 classpath（JavaFX 17 + 所有依赖）
CP=""
for f in "$LIBDIR"/*.jar; do
    CP="$CP:$f"
done

# 编译
echo "编译中 (JDK 17)..."
rm -rf "$CLASSDIR"
mkdir -p "$CLASSDIR"
find src/main/java -name "*.java" > sources.txt
"$JAVAC" -encoding UTF-8 --release 11 -cp "$CP" -d "$CLASSDIR" @sources.txt
rm sources.txt

# 打包 Fat JAR
echo "打包 $JARFILE ..."
rm -f "$JARFILE"

cd "$CLASSDIR"
for f in ../"$LIBDIR"/*.jar; do
    "$JAR" xf "$f"
done
rm -f META-INF/*.SF META-INF/*.DSA META-INF/*.RSA 2>/dev/null

# 复制资源文件
cp -r ../src/main/resources/* . 2>/dev/null || true

echo "Main-Class: com.rocketmq.manager.App" > ../manifest.txt
"$JAR" cfm ../"$JARFILE" ../manifest.txt .
cd ..

echo ""
echo "完成: $(pwd)/$JARFILE"
echo "运行: /opt/homebrew/opt/openjdk@17/bin/java -jar $JARFILE"
