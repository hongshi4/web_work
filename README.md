# 大富翁金融服务公司贷款 CRM

本项目按业务场景实现三部分：

- 后端：Spring Boot，提供客户、合同、金融审核、放款、服务费、工作日志、公海、迁移、业绩统计 API。
- PC 端：面向总经理、战区总监、部门经理、金融部、会计、管理员。
- 移动端：面向销售代表，支持手机录入客户、查重、跟进、公海领取、日志提交。

当前后端默认使用 H2 快速运行，也支持切换 MySQL。业务数据会保存到 `crm_state` 表；后续正式版可再按 `docs/schema.sql` 拆成规范业务表。

## 本机环境检查

已检测到：

- JDK 17：`C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`
- Maven 3.9.15：`E:\jh\Maven\apache-maven-3.9.15`
- MySQL 服务：服务名 `MySQL`，状态 Running
- Node.js：`v24.14.1`
- npm：`npm.cmd 11.11.0`

当前 `JAVA_HOME`、Maven `bin`、MySQL `bin` 还没有加入系统 `Path`。项目提供了 `.cmd` 脚本，会临时设置 JDK 和 Maven 路径。

## 后续可能还需要的环境/包

- MySQL 命令行客户端 `mysql.exe`：如果你要在命令行执行数据库初始化脚本，需要把 MySQL `bin` 目录加入 `Path`。
- VS Code 插件：Extension Pack for Java、Vue - Official。
- 前端包：Vue 3、Vite、`@vitejs/plugin-vue`，运行 `npm.cmd install` 自动安装。
- 可选：Docker Desktop、Redis、MinIO。后续做部署、异步任务、合同附件对象存储时再加。

## 运行后端

开发期先用 H2：

```powershell
scripts\start-backend-h2.cmd
```

使用 MySQL 前，先用 root 账号执行 `scripts\mysql-init.sql` 创建数据库和业务账号。脚本默认会创建：

- 数据库：`dafuweng_crm`
- 用户：`dafuweng`
- 密码：`Dafuweng@123456`

然后运行：

```powershell
scripts\start-backend-mysql.cmd
```

如果你想使用自己的数据库账号，可以先设置：

```powershell
$env:DB_USER="你的账号"
$env:DB_PASSWORD="你的密码"
scripts\start-backend-mysql.cmd
```

后端访问：

- Spring Boot 托管 PC 页面：http://localhost:8080/pc/
- Spring Boot 托管移动页面：http://localhost:8080/mobile/
- API 健康检查：http://localhost:8080/api/health
- H2 控制台：http://localhost:8080/h2-console

如果 Vue 控制台出现 `http proxy error`、`ECONNREFUSED`，表示前端已经启动，但 Spring Boot 后端 `localhost:8080` 没启动或端口不对。先运行上面的后端启动脚本，再运行 Vue 前端即可。

## 默认账号

- 超级管理员：`admin` / `123456`
- 总经理：`gm` / `123456`
- 第一战区总监：`director1` / `123456`
- 金融部经理：`finance_manager` / `123456`
- 金融专员：`finance1` / `123456`
- 会计：`accountant` / `123456`
- 销售代表：`rep-1-a` / `123456`

登录页和注册页都需要输入验证码，点击验证码图片可以刷新。

## 安装 Vue3 前端依赖

现在根目录已经配置为 npm workspace，因此你可以在项目根目录运行：

```powershell
npm.cmd install
```

如果遇到 `EPERM` 并提示 npm-cache 权限问题，可以先清理或指定项目内缓存：

```powershell
npm.cmd install --cache .npm-cache
```

也可以分别进入两个前端目录安装：

```powershell
cd frontend\pc
npm.cmd install

cd ..\mobile
npm.cmd install
```

## 运行 Vue3 前端

先启动后端，再启动前端。

PC 端：

```powershell
npm.cmd run dev:pc
```

访问：http://localhost:5173

移动端：

```powershell
npm.cmd run dev:mobile
```

访问：http://localhost:5174

## 更多文档

- `docs/environment.md`
- `docs/technology.md`
- `docs/business-modules.md`
- `docs/api.md`
- `docs/vue3-guide.md`
- `docs/permission-and-public-pool.md`
