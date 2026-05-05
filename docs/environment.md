# 环境配置清单

## 当前机器检查结果

已检测到：

- Node.js：`v24.14.1`
- npm：`npm.cmd 11.11.0`
- JDK 17：`C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`
- Maven 3.9.15：`E:\jh\Maven\apache-maven-3.9.15`
- MySQL 服务：服务名 `MySQL`，状态 Running

尚未进入 `Path`：

- `java`
- `mvn`
- `mysql`

因此项目提供了 `.cmd` 脚本临时设置 JDK 和 Maven 路径。

PowerShell 还存在执行策略限制：`.ps1` 脚本被禁用，会影响 `npm`、用户 profile 等脚本。临时规避方式是使用 `.cmd` 命令；长期可执行：

```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```

## 临时配置 Java 和 Maven

```powershell
$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
$env:Path="$env:JAVA_HOME\bin;E:\jh\Maven\apache-maven-3.9.15\bin;$env:Path"
java -version
mvn -v
```

## 建议永久配置

系统环境变量：

- `JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`
- `MAVEN_HOME=E:\jh\Maven\apache-maven-3.9.15`

加入 `Path`：

- `%JAVA_HOME%\bin`
- `%MAVEN_HOME%\bin`
- MySQL 的 `bin` 目录，例如 `C:\Program Files\MySQL\MySQL Server 8.0\bin`

## 必要环境

- JDK 17：已安装。
- Maven 3.9+：已安装。
- MySQL 8：服务已运行。
- Node.js + npm：已安装。

## 前端依赖

两个 Vue3 项目都会使用：

- `vue`
- `vite`
- `@vitejs/plugin-vue`

安装命令：

```powershell
npm.cmd install
```

这条命令需要在项目根目录执行。根目录的 `package.json` 使用 npm workspace 管理 `frontend/pc` 和 `frontend/mobile` 两个 Vue3 项目。

## 可选环境

- Redis：客户超期进入公海、通知、排名发布等异步任务。
- MinIO：身份证、营业执照、合同附件等文件存储。
- Docker Desktop：统一部署 MySQL、Redis、MinIO 和后端服务。
- VS Code 插件：Extension Pack for Java、Vue - Official。

## 千问配置

后端会读取 `backend/config/local-secrets.properties`，修改后需要重启后端服务。

```properties
DASHSCOPE_API_KEY=sk-你的百炼通用APIKey
DASHSCOPE_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
DASHSCOPE_MODEL=qwen-plus
```

如果使用阿里云 Coding Plan 专属 API Key：

```properties
DASHSCOPE_API_KEY=sk-sp-你的CodingPlan专属APIKey
DASHSCOPE_BASE_URL=https://coding.dashscope.aliyuncs.com/v1
DASHSCOPE_MODEL=qwen3.5-plus
```

注意：

- 百炼 Model Studio 通用 API Key 通常是 `sk-` 开头，对应 DashScope 兼容接口。
- Coding Plan 专属 API Key 是 `sk-sp-` 开头，必须搭配 `https://coding.dashscope.aliyuncs.com/v1`。
- `DASHSCOPE_BASE_URL` 必须和 API Key 类型及所属地域一致。华北 2（北京）使用 `https://dashscope.aliyuncs.com/compatible-mode/v1`，新加坡使用 `https://dashscope-intl.aliyuncs.com/compatible-mode/v1`，美国（弗吉尼亚）使用 `https://dashscope-us.aliyuncs.com/compatible-mode/v1`。
- 如果模型不确定，先用 `qwen-plus` 验证链路，再切换到当前地域已开通的模型，例如 `qwen3.5-plus`。
- 如果调用 `qwen3.6-plus` 返回 `AllocationQuota.FreeTierOnly`，说明该模型免费额度已用完且控制台开启了“仅使用免费额度”。可以关闭该模式启用付费调用，或临时切换到仍可用的模型。

## 启动

H2：

```powershell
scripts\start-backend-h2.cmd
```

MySQL：

```powershell
scripts\start-backend-mysql.cmd
```

默认 MySQL 账号来自 `scripts/mysql-init.sql`：

- `DB_NAME=dafuweng_crm`
- `DB_USER=dafuweng`
- `DB_PASSWORD=Dafuweng@123456`

Vue3 PC：

```powershell
npm.cmd run dev:pc
```

Vue3 移动端：

```powershell
npm.cmd run dev:mobile
```
