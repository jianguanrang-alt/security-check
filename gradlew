#!/bin/sh
#
# 精简版 Gradle Wrapper 启动脚本（POSIX：macOS / Linux / Git Bash）
# 需要同仓库的 gradle/wrapper/gradle-wrapper.jar 与 gradle-wrapper.properties。
# 若要换回官方完整版（含 Cygwin/MinGW 适配），在项目根目录执行：
#   gradle wrapper --gradle-version 8.2

app_path=$0

# 解析软链接，拿到脚本真实位置
while [ -h "$app_path" ]; do
    ls=$(ls -ld "$app_path")
    link=${ls#*' -> '}
    case $link in
        /*) app_path=$link ;;
        *)  app_path=$(dirname "$app_path")/$link ;;
    esac
done

APP_HOME=$(cd "$(dirname "$app_path")" && pwd -P) || exit 1
JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$JAR" ]; then
    echo "缺少 gradle/wrapper/gradle-wrapper.jar" >&2
    echo "请在项目根目录执行：gradle wrapper --gradle-version 8.2" >&2
    exit 1
fi

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVACMD=java
else
    echo "未找到 java：请设置 JAVA_HOME，或把 java 加入 PATH" >&2
    exit 1
fi

exec "$JAVACMD" -Xmx64m -Xms64m \
    -Dorg.gradle.appname="${0##*/}" \
    -classpath "$JAR" \
    org.gradle.wrapper.GradleWrapperMain "$@"
