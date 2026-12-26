# 校园兼职信息发布平台

一个基于 Spring Boot + Vue 的最小可运行版本，包含管理员发布兼职、学生申请、申请沟通与进度、完成后的评价反馈。

## 前置条件

运行项目源码中的一键脚本，需要：

- **JDK 17 或更高版本**（一键脚本需要 `java` 和 `javac`）
- **Node.js 20.19+ 或 22.12+**，并带 npm
- **Maven 3.9 或更高版本**
- 首次构建时可访问 npm 和 Maven 仓库，以下载依赖
- 本机 **8080 端口空闲**

不需要 Docker 或 MySQL。项目内嵌 H2 文件数据库。脚本只在缺少 `frontend/node_modules` 时安装 npm 依赖，然后构建并启动应用。

## Windows 一键部署

双击项目根目录的 [`run-windows.bat`](./run-windows.bat)。脚本会检查工具、构建前端和后端，然后在命令窗口启动应用。关闭窗口或按 `Ctrl+C` 可停止服务。

## macOS 一键部署

首次使用时，在终端为脚本添加执行权限：

```bash
chmod +x run-macos.command
```

之后双击 [`run-macos.command`](./run-macos.command)，或在终端运行 `./run-macos.command`。脚本会构建并启动应用；按 `Ctrl+C` 停止。

## 已打包 JAR 的运行条件

如果已经有 `backend/target/campus-jobs-0.1.0.jar`，运行机器只需要 Java 17 或更高版本的 JRE/JDK，不需要 Node.js、npm、Maven 或 Docker。在项目的 `backend` 目录运行：

```bash
java -jar target/campus-jobs-0.1.0.jar
```

Windows 和 macOS 都可以运行同一个 JAR。启动后访问 `http://localhost:8080`。首次启动创建的管理员账号为 `admin`，密码为 `admin123456`。可在首次启动前通过 `APP_ADMIN_USERNAME` 和 `APP_ADMIN_PASSWORD` 环境变量修改。H2 数据文件保存在 `backend/data/`。

## 手动打包

在项目根目录依次运行：

```bash
cd frontend
npm run build
cd ../backend
mvn -DskipTests package
java -jar target/campus-jobs-0.1.0.jar
```

前端静态文件会打入后端 JAR。

## 前端开发模式

需要单独调试前端时，先启动后端，再在另一个终端运行：

```bash
cd frontend
npm install
npm run dev
```

打开 `http://localhost:5173`。学生可以在登录页注册；管理员使用上面的初始账号登录。Vite 会将 `/api` 请求转发到后端 8080 端口。

## 文档

- [产品需求文档](./prd.md)
- [实现方案](./implement.md)
