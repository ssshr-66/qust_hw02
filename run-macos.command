#!/bin/bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

for TOOL in java javac mvn node npm; do
  if ! command -v "$TOOL" >/dev/null 2>&1; then
    echo "缺少 $TOOL。请先安装 README 中列出的开发环境。"
    read -r -p "按回车退出..." _
    exit 1
  fi
done

node "$ROOT_DIR/scripts/check-prereqs.js"

echo "正在安装前端依赖并构建页面..."
cd "$ROOT_DIR/frontend"
if [ ! -d node_modules ]; then
  npm ci --no-audit --no-fund
fi
npm run build

echo "正在打包 Spring Boot 应用..."
cd "$ROOT_DIR/backend"
mvn -DskipTests package

echo "启动成功后访问 http://localhost:8080"
echo "管理员初始账号：admin / admin123456"
java -jar target/campus-jobs-0.1.0.jar
