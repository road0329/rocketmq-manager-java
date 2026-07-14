#!/bin/bash
set -e

# ============================================================
# RocketMQ Manager — Windows 打包脚本（精简版，不含 JRE）
# 用户需自行安装包含 JavaFX 的 JDK 8（如 Liberica JDK 8 Full）
# ============================================================

APP_NAME="RocketMQ Manager"
APP_VERSION="1.0.0"
MAIN_CLASS="com.rocketmq.manager.App"

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_JAR="$PROJECT_DIR/rocketmq-manager.jar"
LIB_DIR="$PROJECT_DIR/lib"
DIST_DIR="$PROJECT_DIR/dist"

WIN_PKG_NAME="RocketMQ-Manager-${APP_VERSION}-Windows"
WIN_PKG_DIR="$DIST_DIR/$WIN_PKG_NAME"
WIN_ZIP="$DIST_DIR/${WIN_PKG_NAME}.zip"

echo "============================================"
echo "  RocketMQ Manager — Windows 打包（精简版）"
echo "============================================"
echo ""

# ── 1. 检查前置条件 ──────────────────────────
if [ ! -f "$APP_JAR" ]; then
    echo "错误: 未找到 $APP_JAR，请先执行 ./build.sh"
    exit 1
fi

if [ ! -d "$LIB_DIR" ]; then
    echo "错误: 未找到 lib/ 目录"
    exit 1
fi

# ── 2. 清理旧产物 ────────────────────────────
echo "[1/5] 清理旧产物..."
rm -rf "$WIN_PKG_DIR"
rm -f "$WIN_ZIP"

# ── 3. 创建目录结构 ──────────────────────────
echo "[2/5] 创建目录结构..."
mkdir -p "$WIN_PKG_DIR/app/lib"

# ── 4. 复制应用 jar 和依赖 ───────────────────
echo "[3/5] 复制应用 jar 和依赖..."
cp "$APP_JAR" "$WIN_PKG_DIR/app/"
DEP_COUNT=0
for f in "$LIB_DIR"/*.jar; do
    cp "$f" "$WIN_PKG_DIR/app/lib/"
    DEP_COUNT=$((DEP_COUNT + 1))
done
echo "  ✓ 应用 jar + $DEP_COUNT 个依赖 jar"

# ── 5. 创建启动器 ─────────────────────────────
echo "[4/5] 创建 Windows 启动器..."

# ── 主启动器 .bat ──
BAT_LAUNCHER="$WIN_PKG_DIR/RocketMQManager.bat"
cat > "$BAT_LAUNCHER" << 'BAT_EOF'
@echo off
chcp 65001 >nul 2>&1
title RocketMQ Manager

REM ============================================================
REM  RocketMQ Manager — Windows 启动器
REM  需要已安装包含 JavaFX 的 JDK 8（如 Liberica JDK 8 Full）
REM ============================================================

set "APP_HOME=%~dp0"
set "JAVA_CMD="

REM 1) 检查内嵌 jre 文件夹（如果用户手动放了一个）
if exist "%APP_HOME%jre\bin\javaw.exe" (
    set "JAVA_CMD=%APP_HOME%jre\bin\javaw.exe"
    goto :found_java
)

REM 2) 检查系统 PATH
where javaw.exe >nul 2>&1
if %errorlevel%==0 (
    set "JAVA_CMD=javaw.exe"
    goto :found_java
)

REM 3) 检查 JAVA_HOME 环境变量
if exist "%JAVA_HOME%\bin\javaw.exe" (
    set "JAVA_CMD=%JAVA_HOME%\bin\javaw.exe"
    goto :found_java
)

REM 4) 扫描常见安装路径
for %%j in (
    "C:\Program Files\Java\jdk1.8.0_*\bin\javaw.exe"
    "C:\Program Files\Java\jre1.8.0_*\bin\javaw.exe"
    "C:\Program Files (x86)\Java\jdk1.8.0_*\bin\javaw.exe"
    "C:\Program Files (x86)\Java\jre1.8.0_*\bin\javaw.exe"
    "C:\Program Files\BellSoft\Liberica*\bin\javaw.exe"
    "C:\Program Files\Zulu\zulu-*\bin\javaw.exe"
    "C:\Program Files\Eclipse Adoptium\jdk-*\bin\javaw.exe"
) do (
    if exist "%%~j" (
        set "JAVA_CMD=%%~j"
        goto :found_java
    )
)

echo ============================================
echo  错误: 未找到 Java 运行环境
echo ============================================
echo.
echo 请安装包含 JavaFX 的 JDK 8:
echo   推荐 Liberica JDK 8 Full (免费开源)
echo   下载地址: https://bell-sw.com/pages/downloads/
echo   选择 "Full" 版本 (包含 JavaFX)
echo.
echo 安装后重新运行本程序即可。
echo.
pause
exit /b 1

:found_java

REM 构建 classpath
set "CP=%APP_HOME%app\rocketmq-manager.jar"
set "CP=%CP%;%APP_HOME%app\lib\*"

REM 启动应用（无控制台窗口）
start "" "%JAVA_CMD%" ^
    -Xmx512m ^
    -Dfile.encoding=UTF-8 ^
    -Duser.language=zh ^
    -Duser.country=CN ^
    -cp "%CP%" ^
    com.rocketmq.manager.App

exit /b 0
BAT_EOF
echo "  ✓ RocketMQManager.bat"

# ── VBS 无窗口启动器 ──
VBS_LAUNCHER="$WIN_PKG_DIR/RocketMQManager.vbs"
cat > "$VBS_LAUNCHER" << 'VBS_EOF'
' RocketMQ Manager — 无控制台窗口启动器
' 双击此文件运行，不会显示黑色命令行窗口
' 需要已安装包含 JavaFX 的 JDK 8

Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
appHome = fso.GetParentFolderName(WScript.ScriptFullName)

javaCmd = ""

' 1) 内嵌 jre 文件夹
If fso.FileExists(appHome & "\jre\bin\javaw.exe") Then
    javaCmd = appHome & "\jre\bin\javaw.exe"
Else
    ' 2) 系统 PATH
    On Error Resume Next
    javaCmd = shell.Exec("where javaw.exe").StdOut.ReadLine()
    On Error GoTo 0
    ' 3) JAVA_HOME
    If javaCmd = "" Then
        Dim javaHome
        javaHome = shell.ExpandEnvironmentStrings("%JAVA_HOME%")
        If fso.FileExists(javaHome & "\bin\javaw.exe") Then
            javaCmd = javaHome & "\bin\javaw.exe"
        End If
    End If
End If

If javaCmd = "" Then
    MsgBox "未找到 Java 运行环境。" & vbCrLf & vbCrLf & _
           "请安装包含 JavaFX 的 JDK 8:" & vbCrLf & _
           "Liberica JDK 8 Full: https://bell-sw.com/pages/downloads/" & vbCrLf & _
           "选择 ""Full"" 版本 (包含 JavaFX)", _
           vbCritical, "RocketMQ Manager"
    WScript.Quit 1
End If

classpath = appHome & "\app\rocketmq-manager.jar;" & appHome & "\app\lib\*"

shell.Run """" & javaCmd & """ -Xmx512m -Dfile.encoding=UTF-8 -Duser.language=zh -Duser.country=CN -cp """ & classpath & """ com.rocketmq.manager.App", 0, False
VBS_EOF
# 复制应用图标（用户可用于创建快捷方式）
if [ -f "$PROJECT_DIR/icon.ico" ]; then
    cp "$PROJECT_DIR/icon.ico" "$WIN_PKG_DIR/"
    echo "  ✓ 应用图标 icon.ico"
fi

# ── 调试模式 .bat ──
DEBUG_BAT="$WIN_PKG_DIR/RocketMQManager-Debug.bat"
cat > "$DEBUG_BAT" << 'DEBUG_EOF'
@echo off
chcp 65001 >nul 2>&1
title RocketMQ Manager (Debug Mode)

set "APP_HOME=%~dp0"
set "JAVA_CMD="

if exist "%APP_HOME%jre\bin\java.exe" (
    set "JAVA_CMD=%APP_HOME%jre\bin\java.exe"
    goto :found_java
)

where java.exe >nul 2>&1
if %errorlevel%==0 (
    set "JAVA_CMD=java.exe"
    goto :found_java
)

if exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
    goto :found_java
)

echo 未找到 Java，请安装包含 JavaFX 的 JDK 8
echo   Liberica JDK 8 Full: https://bell-sw.com/pages/downloads/
pause
exit /b 1

:found_java

set "CP=%APP_HOME%app\rocketmq-manager.jar"
set "CP=%CP%;%APP_HOME%app\lib\*"

echo ============================================
echo  RocketMQ Manager — Debug Mode
echo  Java: %JAVA_CMD%
echo ============================================
echo.

"%JAVA_CMD%" ^
    -Xmx512m ^
    -Dfile.encoding=UTF-8 ^
    -Duser.language=zh ^
    -Duser.country=CN ^
    -cp "%CP%" ^
    com.rocketmq.manager.App

echo.
echo 应用已退出 (代码: %errorlevel%)
pause
DEBUG_EOF
echo "  ✓ RocketMQManager-Debug.bat (调试模式)"

# ── 6. 创建 README ───────────────────────────
echo "[5/5] 创建说明文件..."
README="$WIN_PKG_DIR/README.txt"
cat > "$README" << 'README_EOF'
============================================
  RocketMQ Manager v1.0.0 — Windows 版
============================================

【前提条件】

  需要安装包含 JavaFX 的 JDK 8（64位）：

  推荐: Liberica JDK 8 Full (免费开源)
  下载: https://bell-sw.com/pages/downloads/
  选择: "Full" 版本 (包含 JavaFX)
  平台: Windows x64

  也可使用其他包含 JavaFX 的 JDK 8：
  - Oracle JDK 8 (1.8.0_202 或更早版本自带 JavaFX)
  - Zulu FX 8
  - Corretto 8 (需单独安装 JavaFX)

【启动方式】

  方式一: 双击 RocketMQManager.vbs
    推荐！不会弹出黑色控制台窗口

  方式二: 双击 RocketMQManager.bat
    标准启动方式

  方式三: 双击 RocketMQManager-Debug.bat
    调试模式，显示控制台日志输出

【目录结构】

  RocketMQ-Manager-1.0.0-Windows/
  ├── RocketMQManager.vbs         无窗口启动 (推荐)
  ├── RocketMQManager.bat         标准启动
  ├── RocketMQManager-Debug.bat   调试模式启动
  ├── icon.ico                    应用图标 (可用于创建快捷方式)
  ├── README.txt                  本说明文件
    └── app/
        ├── rocketmq-manager.jar    主程序
        └── lib/                    依赖库 (21个jar)

【也可以内嵌 JRE】

  如果不想安装系统级 Java，可以将 JRE 文件夹
  放到程序目录下:

    RocketMQ-Manager-1.0.0-Windows/
      └── jre/
          └── bin/
              └── javaw.exe

  启动器会自动优先使用内嵌 JRE。

【常见问题】

  Q: 提示"未找到 Java 运行环境"
  A: 请安装 Liberica JDK 8 Full，或将 JRE 文件夹
     放到程序目录下的 jre/ 文件夹中

  Q: 程序启动后白屏或报 NoClassDefFoundError
  A: Java 不包含 JavaFX，请使用 Liberica JDK 8 Full

  Q: 连接 RocketMQ 很慢
  A: 首次连接需要初始化 MQClient，约10-15秒，
     程序已优化预热机制，后续切换会很快

  Q: 如何查看运行日志
  A: 使用 Debug 模式启动，或查看用户目录下的
     .rocketmq-manager/logs/ 文件夹

【项目地址】

  https://gitee.com/road0329/rocketmq-manager-java

============================================
  Copyright (c) 2026 road0329
============================================
README_EOF
echo "  ✓ README.txt"

# ── 7. 打包 ZIP ──────────────────────────────
echo ""
echo "生成 ZIP 包..."
cd "$DIST_DIR"
zip -r -q "$WIN_ZIP" "$WIN_PKG_NAME" -x "*.DS_Store"
ZIP_SIZE=$(du -sh "$WIN_ZIP" | cut -f1)

echo ""
echo "============================================"
echo "  打包完成！"
echo "============================================"
echo ""
echo "  包结构验证:"
[ -f "$WIN_PKG_DIR/RocketMQManager.bat" ] && echo "    ✓ RocketMQManager.bat" || echo "    ✗ .bat 缺失"
[ -f "$WIN_PKG_DIR/RocketMQManager.vbs" ] && echo "    ✓ RocketMQManager.vbs" || echo "    ✗ .vbs 缺失"
[ -f "$WIN_PKG_DIR/RocketMQManager-Debug.bat" ] && echo "    ✓ RocketMQManager-Debug.bat" || echo "    ✗ Debug.bat 缺失"
[ -f "$WIN_PKG_DIR/README.txt" ] && echo "    ✓ README.txt" || echo "    ✗ README 缺失"
[ -f "$WIN_PKG_DIR/icon.ico" ] && echo "    ✓ 应用图标 icon.ico" || echo "    ✗ 图标缺失"
[ -f "$WIN_PKG_DIR/app/rocketmq-manager.jar" ] && echo "    ✓ 应用 jar" || echo "    ✗ 应用 jar 缺失"
[ -d "$WIN_PKG_DIR/app/lib" ] && echo "    ✓ 依赖库 ($DEP_COUNT 个 jar)" || echo "    ✗ 依赖库缺失"
echo ""
echo "  ZIP 路径: $WIN_ZIP"
echo "  ZIP 大小: $ZIP_SIZE"
echo ""
echo "  使用方法:"
echo "    1. 将 ZIP 复制到 Windows 电脑"
echo "    2. 解压到任意目录"
echo "    3. 确保已安装 JDK 8 (含 JavaFX)"
echo "    4. 双击 RocketMQManager.vbs 运行"
echo ""
