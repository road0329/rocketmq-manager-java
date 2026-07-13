#!/bin/bash
set -e

# ============================================================
# RocketMQ Manager — macOS 打包脚本（精简版，不含 JRE）
# 用户需自行安装包含 JavaFX 的 JDK 8（如 Liberica JDK 8 Full）
# 输出：RocketMQ Manager.app + RocketMQ-Manager-1.0.0.dmg
# ============================================================

APP_NAME="RocketMQ Manager"
APP_EXEC="RocketMQManager"
APP_VERSION="1.0.0"
BUNDLE_ID="com.rocketmq.manager"
MAIN_CLASS="com.rocketmq.manager.App"

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_JAR="$PROJECT_DIR/rocketmq-manager.jar"
LIB_DIR="$PROJECT_DIR/lib"
ICON_FILE="$PROJECT_DIR/icon.icns"

DIST_DIR="$PROJECT_DIR/dist"
APP_BUNDLE="$DIST_DIR/${APP_NAME}.app"
DMG_FILE="$DIST_DIR/RocketMQ-Manager-${APP_VERSION}.dmg"

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo "============================================"
echo "  RocketMQ Manager — macOS 打包（精简版）"
echo "============================================"
echo ""

# ── 1. 检查前置条件 ──────────────────────────
if [ ! -f "$APP_JAR" ]; then
    echo -e "${RED}错误: 未找到 $APP_JAR，请先执行 ./build.sh${NC}"
    exit 1
fi

if [ ! -d "$LIB_DIR" ]; then
    echo -e "${RED}错误: 未找到 lib/ 目录${NC}"
    exit 1
fi

if ! command -v hdiutil >/dev/null 2>&1; then
    echo -e "${RED}错误: 未找到 hdiutil，本脚本只可在 macOS 上运行${NC}"
    exit 1
fi

# ── 2. 清理旧产物 ────────────────────────────
echo "[1/5] 清理旧产物..."
rm -rf "$APP_BUNDLE"
rm -f "$DMG_FILE"
rm -rf "$DIST_DIR/_dmg_staging"

# ── 3. 创建 .app 目录结构 ────────────────────
echo "[2/5] 创建 .app 目录结构..."
mkdir -p "$APP_BUNDLE/Contents/MacOS"
mkdir -p "$APP_BUNDLE/Contents/Java"
mkdir -p "$APP_BUNDLE/Contents/Resources"
mkdir -p "$APP_BUNDLE/Contents/PlugIns"

# ── 4. 复制应用 jar 和依赖 ───────────────────
echo "[3/5] 复制应用 jar 和依赖..."
cp "$APP_JAR" "$APP_BUNDLE/Contents/Java/"
DEP_COUNT=0
for f in "$LIB_DIR"/*.jar; do
    cp "$f" "$APP_BUNDLE/Contents/Java/"
    DEP_COUNT=$((DEP_COUNT + 1))
done
echo "  ✓ 应用 jar + $DEP_COUNT 个依赖 jar"

# ── 5. 复制图标 ──────────────────────────────
if [ -f "$ICON_FILE" ]; then
    cp "$ICON_FILE" "$APP_BUNDLE/Contents/Resources/app.icns"
    echo "  ✓ 图标已复制"
else
    echo "  - 使用默认图标（未找到 icon.icns，可放置 icon.icns 到项目根目录自定义）"
fi

# ── 6. 创建 Info.plist ───────────────────────
echo "[4/5] 创建 Info.plist..."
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
    <string>10.12</string>
    <key>LSApplicationCategoryType</key>
    <string>public.app-category.developer-tools</string>
    <key>NSHighResolutionCapable</key>
    <true/>
    <key>NSHumanReadableCopyright</key>
    <string>Copyright © 2026 road0329. All rights reserved.</string>
</dict>
</plist>
PLIST_EOF

# ── 7. 创建 PkgInfo ──────────────────────────
echo "APPL????" > "$APP_BUNDLE/Contents/PkgInfo"

# ── 8. 创建可执行启动器 ──────────────────────
echo "[5/5] 创建启动器..."
LAUNCHER="$APP_BUNDLE/Contents/MacOS/$APP_EXEC"

cat > "$LAUNCHER" << 'LAUNCHER_EOF'
#!/bin/bash
# RocketMQ Manager — macOS 启动器（精简版）
# 不含内嵌 JRE，用户需自行安装包含 JavaFX 的 JDK 8

# 解析 .app bundle 路径
APP_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JAVA_DIR="$APP_ROOT/Java"
PLUGINS_DIR="$APP_ROOT/PlugIns"

# ── 查找 Java ───────────────────────────────
find_java() {
    # 1) 检查 .app 内嵌 JRE (标准位置: Contents/PlugIns/jre)
    if [ -x "$PLUGINS_DIR/jre/bin/java" ]; then
        echo "$PLUGINS_DIR/jre/bin/java"; return
    fi
    # 2) 检查 .app 内嵌 JRE (备用位置: Contents/jre)
    if [ -x "$APP_ROOT/jre/bin/java" ]; then
        echo "$APP_ROOT/jre/bin/java"; return
    fi
    # 2) 检查 JAVA_HOME
    if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
        echo "$JAVA_HOME/bin/java"; return
    fi
    # 3) 检查系统 PATH
    if command -v java >/dev/null 2>&1; then
        echo "java"; return
    fi
    # 4) 扫描常见 macOS JDK 安装路径
    for jvm in \
        /Library/Java/JavaVirtualMachines/jdk1.8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/jdk-8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/liberica-jdk-8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/liberica-jdk-8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/zulu-8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/corretto-8*.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/graalvm-ce-java8*.jdk/Contents/Home
    do
        if [ -x "$jvm/bin/java" ]; then
            echo "$jvm/bin/java"; return
        fi
    done
    # 未找到
    echo ""
}

JAVA_CMD=$(find_java)

if [ -z "$JAVA_CMD" ]; then
    MSG='未找到 Java 运行环境。\n\n请安装包含 JavaFX 的 JDK 8（例如 Liberica JDK 8 Full），或将 JRE 放到 "RocketMQ Manager.app/Contents/PlugIns/jre" 目录。'
    osascript -e "display dialog \"$MSG\" buttons {\"OK\"} default button 1 with icon stop with title \"RocketMQ Manager\"" >/dev/null 2>&1 || true
    echo "ERROR: Java not found. Please install JDK 8 with JavaFX." >&2
    exit 1
fi

# ── 构建 classpath ───────────────────────────
CP="$JAVA_DIR/rocketmq-manager.jar"
for f in "$JAVA_DIR"/*.jar; do
    [ -f "$f" ] && [ "$(basename "$f")" != "rocketmq-manager.jar" ] && CP="$CP:$f"
done

# ── 启动应用 ─────────────────────────────────
exec "$JAVA_CMD" \
    -Xmx512m \
    -Dfile.encoding=UTF-8 \
    -Duser.language=zh \
    -Duser.country=CN \
    -cp "$CP" \
    com.rocketmq.manager.App "$@"
LAUNCHER_EOF

chmod +x "$LAUNCHER"

# ── 9. 创建命令行调试启动器 ──────────────────
DEBUG_CMD="$DIST_DIR/RocketMQManager-Debug.command"
cat > "$DEBUG_CMD" << 'DEBUG_EOF'
#!/bin/bash
# RocketMQ Manager — macOS 调试启动器
# 命令行运行，显示日志输出

APP_PATH="$(cd "$(dirname "$0")" && pwd)/RocketMQ Manager.app"
if [ ! -d "$APP_PATH" ]; then
    echo "错误: 未找到 RocketMQ Manager.app"
    exit 1
fi

exec "$APP_PATH/Contents/MacOS/RocketMQManager"
DEBUG_EOF
chmod +x "$DEBUG_CMD"

# ── 10. 创建 README ───────────────────────────
README="$DIST_DIR/README-macOS.txt"
cat > "$README" << 'README_EOF'
============================================
  RocketMQ Manager v1.0.0 — macOS 版
============================================

【前提条件】

  需要安装包含 JavaFX 的 JDK 8（64位）：

  推荐: Liberica JDK 8 Full (免费开源)
  下载: https://bell-sw.com/pages/downloads/
  选择: "Full" 版本 (包含 JavaFX)
  平台: macOS x64

  也可使用其他包含 JavaFX 的 JDK 8：
  - Oracle JDK 8 (1.8.0_202 或更早版本自带 JavaFX)
  - Zulu FX 8
  - Corretto 8 (需单独安装 JavaFX)

  注意：Apple Silicon (M1/M2/M3) 电脑请使用 Rosetta 运行 x64 JDK 8。

【安装方式】

  1. 双击打开 RocketMQ-Manager-1.0.0.dmg
  2. 将 "RocketMQ Manager.app" 拖到 "Applications" 文件夹
  3. 首次运行时：
     - 在 Finder 中打开 "应用程序"
     - 右键 "RocketMQ Manager.app" → "打开"
     - 在弹出的 Gatekeeper 提示中点击 "打开"

  注意：由于未进行 Apple 开发者签名，第一次运行会提示
  "无法验证开发者"。请通过右键→打开的方式绕过。

【启动方式】

  方式一: 双击 "RocketMQ Manager.app"（标准方式）
  方式二: 双击 "RocketMQManager-Debug.command"（调试模式，显示日志）
  方式三: 命令行运行
      open "/Applications/RocketMQ Manager.app"

【目录结构】

  RocketMQ Manager.app/
    ├── Contents/
        ├── Info.plist           应用配置
        ├── MacOS/
        │   └── RocketMQManager  启动脚本
        ├── Java/
        │   ├── rocketmq-manager.jar  主程序
        │   └── lib/                  依赖库
        └── Resources/
            └── app.icns           应用图标

【也可以内嵌 JRE】

  如果不想安装系统级 Java，可以将 JRE 文件夹放到：

    /Applications/RocketMQ Manager.app/Contents/PlugIns/jre

  启动器会自动优先使用内嵌 JRE。

  注意：macOS 的 JRE 必须是完整的 JDK/JRE 目录，包含 bin/java。

【常见问题】

  Q: 提示"未找到 Java 运行环境"
  A: 请安装 Liberica JDK 8 Full，或将 JRE 文件夹放到
     RocketMQ Manager.app/Contents/PlugIns/jre 目录

  Q: 程序启动后白屏或报 NoClassDefFoundError
  A: Java 不包含 JavaFX，请使用 Liberica JDK 8 Full

  Q: 连接 RocketMQ 很慢
  A: 首次连接需要初始化 MQClient，约10-15秒，
     程序已优化预热机制，后续切换会很快

  Q: 如何查看运行日志
  A: 使用 Debug 启动器，或查看用户目录下的
     ~/.rocketmq-manager/logs/ 文件夹

【项目地址】

  https://gitee.com/road0329/rocketmq-manager-java

============================================
  Copyright (c) 2026 road0329
============================================
README_EOF

# ── 11. 验证 .app 结构 ───────────────────────
echo ""
echo "============================================"
echo "  .app 打包完成，开始生成 DMG"
echo "============================================"
echo ""

echo "  .app 结构验证:"
[ -f "$APP_BUNDLE/Contents/Info.plist" ] && echo "    ✓ Info.plist" || echo "    ✗ Info.plist 缺失"
[ -f "$APP_BUNDLE/Contents/MacOS/$APP_EXEC" ] && echo "    ✓ 启动器" || echo "    ✗ 启动器缺失"
[ -f "$APP_BUNDLE/Contents/Java/rocketmq-manager.jar" ] && echo "    ✓ 应用 jar" || echo "    ✗ 应用 jar 缺失"
[ -d "$APP_BUNDLE/Contents/Java" ] && echo "    ✓ 依赖库 ($DEP_COUNT 个 jar)" || echo "    ✗ 依赖库缺失"
[ -f "$README" ] && echo "    ✓ README-macOS.txt" || echo "    ✗ README 缺失"

APP_SIZE=$(du -sh "$APP_BUNDLE" | cut -f1)
echo ""
echo "  .app 路径: $APP_BUNDLE"
echo "  .app 大小: $APP_SIZE"
echo ""

# ── 12. 生成 DMG ─────────────────────────────
echo "[DMG] 创建 DMG 临时目录..."
DMG_STAGING="$DIST_DIR/_dmg_staging"
mkdir -p "$DMG_STAGING"

# 复制 .app 和 README 到 staging
cp -R "$APP_BUNDLE" "$DMG_STAGING/"
cp "$README" "$DMG_STAGING/README.txt"

# 创建 Applications 快捷方式
ln -s /Applications "$DMG_STAGING/Applications"

# 创建 DMG 图标布局脚本（可选，让 DMG 窗口更美观）
DMG_DSSTORE_SCRIPT="$DMG_STAGING/.layout.scpt"
cat > "$DMG_DSSTORE_SCRIPT" << 'APPLESCRIPT_EOF'
tell application "Finder"
    tell disk "RocketMQ Manager"
        open
        set current view of container window to icon view
        set toolbar visible of container window to false
        set statusbar visible of container window to false
        set the bounds of container window to {100, 100, 600, 420}
        set theViewOptions to icon view options of container window
        set arrangement of theViewOptions to not arranged
        set icon size of theViewOptions to 80
        set text size of theViewOptions to 12
        set position of item "RocketMQ Manager.app" of container window to {130, 160}
        set position of item "Applications" of container window to {380, 160}
        set position of item "README.txt" of container window to {255, 280}
        close
    end tell
end tell
APPLESCRIPT_EOF

echo "[DMG] 使用 hdiutil 生成压缩镜像..."
rm -f "$DMG_FILE"
# 先生成未压缩的临时镜像，再转换为压缩 DMG
TMP_DMG="$DIST_DIR/_tmp.dmg"
rm -f "$TMP_DMG"

hdiutil create \
    -volname "RocketMQ Manager" \
    -srcfolder "$DMG_STAGING" \
    -ov -format UDRW \
    -size 100m \
    "$TMP_DMG" 2>&1 | grep -v "^created:" || true

# 挂载临时镜像以设置布局
MOUNT_POINT="/Volumes/RocketMQ Manager"
if [ -d "$MOUNT_POINT" ]; then
    hdiutil detach "$MOUNT_POINT" -force 2>/dev/null || true
fi

DEVICE=$(hdiutil attach "$TMP_DMG" -readwrite -noverify -noautoopen 2>/dev/null | grep -o '/dev/disk[0-9]*[a-z]*' | head -1)
if [ -n "$DEVICE" ]; then
    # 等待 Finder 识别
    sleep 2
    # 使用 AppleScript 设置布局
    if osascript "$DMG_DSSTORE_SCRIPT" 2>/dev/null; then
        echo "  ✓ DMG 窗口布局已设置"
    else
        echo "  - DMG 窗口布局设置失败（不影响使用）"
    fi
    sleep 1
    # 关闭所有 Finder 窗口
    osascript -e 'tell application "Finder" to close every window' 2>/dev/null || true
    # 卸载镜像
    hdiutil detach "$MOUNT_POINT" -force 2>/dev/null || true
fi

# 转换为压缩 DMG
hdiutil convert "$TMP_DMG" -format UDZO -o "$DMG_FILE" 2>&1 | grep -v "^created:" || true
rm -f "$TMP_DMG"
rm -rf "$DMG_STAGING"

# ── 13. 最终验证 ─────────────────────────────
echo ""
echo "============================================"
echo "  打包完成！"
echo "============================================"
echo ""

if [ -f "$DMG_FILE" ]; then
    DMG_SIZE=$(du -sh "$DMG_FILE" | cut -f1)
    echo "  ✓ DMG 文件: $DMG_FILE"
    echo "  ✓ DMG 大小: $DMG_SIZE"
else
    echo -e "  ${RED}✗ DMG 生成失败${NC}"
    exit 1
fi

echo ""
echo "  输出文件:"
echo "    $DMG_FILE"
echo "    $APP_BUNDLE"
echo "    $DEBUG_CMD"
echo "    $README"
echo ""
echo "  使用方法:"
echo "    1. 双击 $DMG_FILE"
echo "    2. 将 'RocketMQ Manager.app' 拖到 Applications"
echo "    3. 首次运行：右键 app → 打开，绕过 Gatekeeper"
echo "    4. 确保系统已安装含 JavaFX 的 JDK 8"
echo ""
