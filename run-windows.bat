@echo off
setlocal
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 goto missing_java
where javac >nul 2>nul
if errorlevel 1 goto missing_jdk
where mvn >nul 2>nul
if errorlevel 1 goto missing_maven
where node >nul 2>nul
if errorlevel 1 goto missing_node
where npm >nul 2>nul
if errorlevel 1 goto missing_npm

node scripts\check-prereqs.js
if errorlevel 1 goto failed

echo 正在安装前端依赖并构建页面...
pushd frontend
if not exist node_modules (
  call npm ci --no-audit --no-fund
  if errorlevel 1 goto failed
)
call npm run build
if errorlevel 1 goto failed
popd

echo 正在打包 Spring Boot 应用...
pushd backend
call mvn -DskipTests package
if errorlevel 1 goto failed
echo 启动成功后访问 http://localhost:8080
echo 管理员初始账号：admin / admin123456
java -jar target\campus-jobs-0.1.0.jar
popd
goto end

:missing_java
echo 缺少 Java。请安装 Java 17 或更高版本。
goto failed
:missing_jdk
echo 缺少 javac。请安装 JDK 17 或更高版本。
goto failed
:missing_maven
echo 缺少 Maven。请安装 Maven 3.9 或更高版本。
goto failed
:missing_node
echo 缺少 Node.js。请安装 Node.js 20.19+ 或 22.12+。
goto failed
:missing_npm
echo 缺少 npm。请重新安装 Node.js 并确保 npm 已加入 PATH。
goto failed
:failed
echo 部署未完成。请查看上方错误信息。
pause
exit /b 1
:end
endlocal
