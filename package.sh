#!/bin/bash
set -e

# ============================================================
# RocketMQ Manager — macOS .app 打包脚本
# 手动构建 .app bundle，内嵌 JRE，无需 javapackager
# 用户无需安装 Java 即可运行
# ============================================================

JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk1.8.0_202.jdk/Contents/Home"
JAR="$JAVA_HOME/bin/jar"

APP_NAME="RocketMQ Manager"
APP_EXEC="RocketMQManager"
APP_VERSION="1.0.0"
BUNDLE_ID="com.rocketmq.manager"
MAIN_CLASS="com.rocketmq.manager.App"

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
CLASSDIR="$PROJECT_DIR/classes"
APP_JAR="$PROJECT_DIR/rocketmq-manager.jar"
LIB_DIR="$PROJECT_DIR/lib"
ICON_FILE="$PROJECT_DIR/icon.icns"

DIST_DIR="$PROJECT_DIR/dist"
APP_BUNDLE="$DIST_DIR/${APP_NAME}.app"

echo "============================================"
echo "  RocketMQ Manager — macOS .app 打包"
echo "============================================"
echo ""

# ── 1. 检查前置条件 ──────────────────────────
if [ ! -f "$APP_JAR" ]; then
    echo "错误: 未找到 $APP_JAR，请先执行 ./build.sh"
    exit 1
fi
if [ ! -d "$JAVA_HOME/jre" ]; then
    echo "错误: 未找到 JRE ($JAVA_HOME/jre)"
    exit 1
fi
if ! xcode-select -p > /dev/null 2>&1; then
    echo "错误: 未找到 Xcode 命令行工具"
    echo "请执行: xcode-select --install"
    exit 1
fi

# ── 2. 清理旧产物 ────────────────────────────
echo "[1/6] 清理旧产物..."
rm -rf "$APP_BUNDLE"

# ── 3. 创建 .app 目录结构 ────────────────────
echo "[2/6] 创建 .app 目录结构..."
mkdir -p "$APP_BUNDLE/Contents/MacOS"
mkdir -p "$APP_BUNDLE/Contents/Java"
mkdir -p "$APP_BUNDLE/Contents/Resources"
mkdir -p "$APP_BUNDLE/Contents/PlugIns"

# ── 4. 复制 JRE（内嵌运行时） ────────────────
echo "[3/6] 复制内嵌 JRE..."
JRE_DEST="$APP_BUNDLE/Contents/PlugIns/Java.runtime"
# 使用 ditto 保留 macOS 文件属性和权限
ditto "$JAVA_HOME/jre" "$JRE_DEST"
JRE_SIZE=$(du -sh "$JRE_DEST" | cut -f1)
echo "  ✓ JRE 已复制 ($JRE_SIZE)"

# ── 5. 复制应用 jar 和依赖 ───────────────────
echo "[4/6] 复制应用 jar 和依赖..."
cp "$APP_JAR" "$APP_BUNDLE/Contents/Java/"
# 复制非 JavaFX 依赖 jar
DEP_COUNT=0
for f in "$LIB_DIR"/*.jar; do
    case "$(basename "$f")" in
        javafx-*) ;; # 跳过 JavaFX jar（JRE 自带）
        *) cp "$f" "$APP_BUNDLE/Contents/Java/"; DEP_COUNT=$((DEP_COUNT + 1)) ;;
    esac
done
echo "  ✓ 应用 jar + $DEP_COUNT 个依赖 jar"

# ── 6. 复制图标 ──────────────────────────────
if [ -f "$ICON_FILE" ]; then
    cp "$ICON_FILE" "$APP_BUNDLE/Contents/Resources/app.icns"
    echo "  ✓ 图标已复制"
else
    echo "  - 使用默认图标（未找到 icon.icns）"
fi

# ── 7. 创建 Info.plist ───────────────────────
echo "[5/6] 创建 Info.plist..."
PLIST="$APP_BUNDLE/Contents/Info.plist"
cat > "$PLIST" << 'PLIST_EOF'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
    <key>CFBundleDevelopmentRegion</key>
    <string>zh_CN</string>
    <key>CFBundleExecutable</key>
    <string>RocketMQManager</string>
    <key>CFBundleIconFile</key>
    <string>app.icns</string>
    <key>CFBundleIdentifier</key>
    <string>com.rocketmq.manager</string>
    <key>CFBundleInfoDictionaryVersion</key>
    <string>6.0</string>
    <key>CFBundleName</key>
    <string>RocketMQ Manager</string>
    <key>CFBundleDisplayName</key>
    <string>RocketMQ Manager</string>
    <key>CFBundlePackageType</key>
    <string>APPL</string>
    <key>CFBundleShortVersionString</key>
    <string>1.0.0</string>
    <key>CFBundleVersion</key>
    <string>1</string>
    <key>CFBundleSignature</key>
    <string>????</string>
    <key>LSMinimumSystemVersion</key>
    <string>10.9</string>
    <key>LSApplicationCategoryType</key>
    <string>public.app-category.developer-tools</string>
    <key>NSHighResolutionCapable</key>
    <true/>
    <key>NSHumanReadableCopyright</key>
    <string>Copyright © 2026 road0329. All rights reserved.</string>
    <key> JVMMainClassName </key>
    <string>com.rocketmq.manager.App</string>
    <key>JVMMainClassName</key>
    <string>com.rocketmq.manager.App</string>
    <key>JVMOptions</key>
    <array>
        <string>-Xmx512m</string>
        <string>-Dfile.encoding=UTF-8</string>
    </array>
    <key> JVMArguments </key>
    <array/>
</dict>
</plist>
PLIST_EOF
echo "  ✓ Info.plist 已创建"

# ── 8. 创建 PkgInfo ──────────────────────────
echo "APPL????" > "$APP_BUNDLE/Contents/PkgInfo"

# ── 9. 创建可执行启动器 ──────────────────────
echo "[6/6] 创建启动器..."
LAUNCHER="$APP_BUNDLE/Contents/MacOS/$APP_EXEC"

cat > "$LAUNCHER" << 'LAUNCHER_EOF'
#!/bin/bash
# RocketMQ Manager — macOS 启动器
# 内嵌 JRE，无需系统安装 Java

# 解析 .app bundle 路径
APP_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAVA_HOME="$APP_ROOT/PlugIns/Java.runtime"
JAVA="$JAVA_HOME/bin/java"

# 构建 classpath — Java 目录下所有 jar
APP_JAR="$APP_ROOT/Java/rocketmq-manager.jar"
CP="$APP_JAR"
for f in "$APP_ROOT"/Java/*.jar; do
    [ -f "$f" ] && [ "$(basename "$f")" != "rocketmq-manager.jar" ] && CP="$CP:$f"
done

# 设置 JavaFX 库路径（JDK 8 自带 JavaFX）
JFXRT="$JAVA_HOME/lib/ext/jfxrt.jar"
if [ -f "$JFXRT" ]; then
    CP="$CP:$JFXRT"
fi

# 启动应用
exec "$JAVA" \
    -Xmx512m \
    -Dfile.encoding=UTF-8 \
    -Duser.language=zh \
    -Duser.country=CN \
    -cp "$CP" \
    com.rocketmq.manager.App "$@"
LAUNCHER_EOF

chmod +x "$LAUNCHER"
echo "  ✓ 启动器已创建"

# ── 10. 验证产物 ─────────────────────────────
echo ""
echo "============================================"
echo "  打包完成！"
echo "============================================"
echo ""

# 检查关键文件
echo "  包结构验证:"
[ -f "$APP_BUNDLE/Contents/Info.plist" ] && echo "    ✓ Info.plist" || echo "    ✗ Info.plist 缺失"
[ -f "$APP_BUNDLE/Contents/MacOS/$APP_EXEC" ] && echo "    ✓ 启动器" || echo "    ✗ 启动器缺失"
[ -f "$APP_BUNDLE/Contents/Java/rocketmq-manager.jar" ] && echo "    ✓ 应用 jar" || echo "    ✗ 应用 jar 缺失"
[ -d "$APP_BUNDLE/Contents/PlugIns/Java.runtime" ] && echo "    ✓ 内嵌 JRE" || echo "    ✗ JRE 缺失"

# 统计
APP_SIZE=$(du -sh "$APP_BUNDLE" | cut -f1)
JAR_COUNT=$(ls "$APP_BUNDLE/Contents/Java/"*.jar 2>/dev/null | wc -l | tr -d ' ')
echo ""
echo "  .app 路径: $APP_BUNDLE"
echo "  总大小:   $APP_SIZE"
echo "  jar 文件: $JAR_COUNT 个"
echo ""
echo "  使用方法:"
echo "    1. 在 Finder 中打开 dist/ 目录"
echo "    2. 将 'RocketMQ Manager.app' 拖到 Applications 文件夹"
echo "    3. 双击运行（首次运行需右键→打开，绕过 Gatekeeper）"
echo ""
echo "  命令行启动:"
echo "    open \"$APP_BUNDLE\""
echo ""

# ── 11. 可选：生成 DMG ───────────────────────
echo "  是否生成 DMG 安装包？(y/N)"
read -r -t 10 RESPONSE || RESPONSE=""
if [ "$RESPONSE" = "y" ] || [ "$RESPONSE" = "Y" ]; then
    DMG_FILE="$DIST_DIR/RocketMQ-Manager-${APP_VERSION}.dmg"
    echo "  生成 DMG..."
    rm -f "$DMG_FILE"
    # 创建临时 DMG 目录
    DMG_STAGING="$DIST_DIR/_dmg_staging"
    mkdir -p "$DMG_STAGING"
    # 创建 Applications 快捷方式
    ln -s /Applications "$DMG_STAGING/Applications"
    # 复制 .app
    cp -R "$APP_BUNDLE" "$DMG_STAGING/"
    # 生成 DMG
    hdiutil create -volname "RocketMQ Manager" \
        -srcfolder "$DMG_STAGING" \
        -ov -format UDZO \
        "$DMG_FILE" 2>&1
    rm -rf "$DMG_STAGING"
    if [ -f "$DMG_FILE" ]; then
        DMG_SIZE=$(du -sh "$DMG_FILE" | cut -f1)
        echo "  ✓ DMG 已生成: $DMG_FILE ($DMG_SIZE)"
    fi
fi

echo ""
