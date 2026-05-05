# 项目结构说明

本文档说明本项目的整体架构、目录职责、关键文件作用、数据流向，以及本地开发时需要注意的运行方式。

## 1. 项目概览

本项目是一个贷款业务管理演示系统，分为三层：

1. `backend`
Spring Boot 后端，负责登录、权限、业务数据、数字客户问答、静态资源托管。

2. `frontend/pc`
PC 端 Vue 3 应用，面向管理层、金融、财务、超级管理员等角色。

3. `frontend/mobile`
移动端 Vue 3 应用，面向销售代表，也支持超级管理员在移动端录入客户。

系统当前默认使用持久化 H2 文件库，数据文件保存在：

`backend/data/dafuweng.mv.db`

如果切换到 MySQL，则使用 Spring Profile `mysql`。

## 2. 根目录结构

```text
web_work/
├─ backend/                  Spring Boot 后端
├─ frontend/                 前端工程
│  ├─ pc/                    PC 端 Vue 3 + Vite
│  └─ mobile/                移动端 Vue 3 + Vite
├─ docs/                     项目文档
├─ scripts/                  Windows 开发/启动脚本
├─ logo.png                  系统 logo 原图
├─ package.json              workspace 根脚本
└─ package-lock.json         workspace 依赖锁文件
```

### 根目录关键文件

- `package.json`
  管理整个 workspace，统一提供 `dev:pc`、`dev:mobile`、`build:pc`、`build:mobile`。

- `logo.png`
  系统 logo 原始文件。前后端构建后都会引用它。

## 3. 后端结构

后端目录：

```text
backend/
├─ config/
│  └─ local-secrets.properties
├─ data/
│  └─ dafuweng.mv.db
├─ src/main/java/com/dafuweng/loancrm/
│  ├─ LoanCrmApplication.java
│  ├─ config/
│  ├─ controller/
│  └─ service/
├─ src/main/resources/
│  ├─ application.yml
│  ├─ schema.sql
│  └─ static/
└─ pom.xml
```

### 3.1 `backend/pom.xml`

后端 Maven 配置。主要依赖：

- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- `h2`
- `mysql-connector-j`

### 3.2 `backend/config/local-secrets.properties`

本地私密配置，不建议提交到版本库。当前主要用于：

- 千问 API Key
- 千问 Base URL
- 千问模型名
- 其他本地运行密钥

### 3.3 `backend/src/main/java`

#### `LoanCrmApplication.java`

Spring Boot 启动入口。

#### `config/WebConfig.java`

Web 层配置，例如静态资源、跨域等基础配置。

#### `controller/ApiExceptionHandler.java`

统一异常处理，把后端异常转成前端可读的 JSON 响应。

#### `controller/CrmController.java`

核心 API 控制器。对外暴露：

- 登录、注册、验证码
- bootstrap 初始化数据
- 客户、合同、进件、收费、工作日志、公海、迁移
- 数字客户聊天
- 业绩统计

#### `service/CrmStore.java`

核心业务服务层，也是最重要的业务逻辑文件。负责：

- 用户登录与注册
- 权限校验
- 客户新增、查重、跟进、意向、签约
- 金融审核、放款、收费
- 公海规则、客户迁移
- bootstrap 首页聚合数据
- 数字客户调用千问

可以把它理解为“业务中枢”。

#### `service/CrmRepository.java`

统一的数据读写层。当前职责：

- 把内存中的业务快照保存到关系表
- 从关系表加载数据
- 兼容旧版 `crm_state` 的迁移
- 写入审计日志 `audit_log`

这层的意义是把“业务逻辑”和“数据库落表细节”分开。

### 3.4 `backend/src/main/resources/application.yml`

后端主配置文件。

当前重点配置：

- `server.port: 8080`
- 默认 H2 文件库：
  `jdbc:h2:file:./data/dafuweng;MODE=MySQL;AUTO_SERVER=TRUE;DATABASE_TO_UPPER=false`
- `spring.config.import`
  自动加载 `local-secrets.properties`
- `app.qwen`
  数字客户调用千问所需配置

MySQL 模式在 `mysql` profile 下生效。

### 3.5 `backend/src/main/resources/schema.sql`

数据库结构定义。当前已经从单一 JSON 快照模式，改成关系表模式。

主要表：

- `crm_user`
- `customer`
- `customer_intention`
- `customer_negotiation`
- `contract`
- `finance_case`
- `service_fee`
- `work_log`
- `customer_transfer`
- `audit_log`

兼容迁移表：

- `crm_state`

说明：

- 业务核心字段已经拆到关系表列中
- 一些复杂嵌套结构仍保存在 `payload` 列中
- 启动时如果旧库只有 `crm_state`，系统会迁移到新结构

### 3.6 `backend/src/main/resources/static`

后端托管前端构建产物和 Live2D 静态资源：

```text
static/
├─ pc/                       PC 前端构建产物
├─ mobile/                   移动端构建产物
├─ assets/                   hash 后的 JS/CSS 等资源
├─ live2d/                   运行时真正使用的 Live2D 资源
└─ logo.png                  运行时 logo
```

浏览器访问时常见路径：

- `/pc/`
- `/mobile/`
- `/assets/...`
- `/live2d/manifest.json`
- `/logo.png`

## 4. 前端结构

### 4.1 `frontend/pc`

PC 端目录：

```text
frontend/pc/
├─ public/
│  ├─ logo.png
│  └─ live2d/
├─ src/
│  ├─ App.vue
│  ├─ main.js
│  └─ styles.css
├─ index.html
├─ vite.config.js
└─ package.json
```

#### `frontend/pc/src/App.vue`

PC 端的核心页面，基本所有业务界面都在这里实现。主要包含：

- 登录/注册
- 业务总览
- 客户管理
- 合同管理
- 金融审核
- 业绩统计
- 数字客户

这里还负责：

- ECharts 图表渲染
- Live2D 数字人初始化
- 数字人播报与张嘴动画
- 页面切换时图表和 Live2D 的重建

这次已经修复：

- 页面首次可见、再次进入空白的问题
- 页面隐藏/切回后图表和数字人不重建的问题

#### `frontend/pc/public/live2d`

这是 Vite 开发模式下实际使用的 Live2D 资源目录。

当前关键文件：

- `manifest.json`
- `highweb-live2d-adapter.js`
- `epsilon_free/...`
- `vendor/...`

开发时浏览器直接通过 `/live2d/...` 访问这里。

### 4.2 `frontend/mobile`

移动端目录：

```text
frontend/mobile/
├─ public/
│  └─ logo.png
├─ src/
│  ├─ App.vue
│  ├─ main.js
│  └─ styles.css
├─ index.html
├─ vite.config.js
└─ package.json
```

#### `frontend/mobile/src/App.vue`

移动端核心页面，功能比 PC 端更轻，偏销售作业流：

- 登录/注册
- 新增客户
- 客户查重
- 我的客户
- 公海客户
- 工作日志
- 我的业绩

这次已经修复：

- 新增客户表单补充身份证号/营业执照号/贷款用途
- 超级管理员在移动端新增客户时可选择“归属销售”
- 移动端录入客户后，PC 超级管理员视角能看到同一份持久化数据

## 5. 数据与权限

### 5.1 客户归属规则

- 销售代表新增客户：默认归自己名下
- 超级管理员新增客户：必须指定归属销售
- 客户所属部门、战区会继承归属销售

### 5.2 可见性规则

在 `CrmStore.visible(...)` 中控制：

- 超级管理员、总经理、财务等角色可看全局
- 战区总监看本战区
- 部门经理看本部门
- 销售代表只看自己名下客户
- 公海客户对所有角色可见

### 5.3 为什么之前会出现“客户重启后消失”

之前有两个原因：

1. 默认数据源是内存 H2，进程结束数据就没了
2. `dev:pc` 脚本在退出时会强制杀掉它拉起的后端

现在已经修复：

- 默认改为 H2 文件库
- `dev:pc` 默认不再自动强停后端

## 6. 启动与构建脚本

### 6.1 根脚本

在项目根目录执行：

```bash
npm.cmd run dev:pc
npm.cmd run dev:mobile
npm.cmd run build:pc
npm.cmd run build:mobile
```

### 6.2 `scripts/dev-pc.ps1`

这是 PC 联调的主脚本。当前逻辑：

1. 先检查 `http://localhost:8080/api/health`
2. 如果后端没启动，则自动后台启动 Spring Boot
3. 后端可用后，直接通过 `node ... vite.js` 启动 PC 前端

脚本会显式使用项目内的 Maven 本地仓库：

`./.m2/repository`

环境变量：

- `DEV_PC_SKIP_FRONTEND=1`
  只检查/启动后端，不启动 Vite

- `DEV_PC_STOP_BACKEND=1`
  在退出前端时，同时停止本脚本拉起的后端

说明：

- 现在 `npm.cmd run dev:pc` 已经不再走 `cmd /c .\scripts\dev-pc.cmd`
- 这样做是为了减少 Windows 下 `Ctrl + C` 时“终止批处理操作吗”的问题

### 6.3 `scripts/dev-pc.cmd`

这是给 Windows 手动执行保留的薄包装脚本，现在只是转发到 `dev-pc.ps1`。

### 6.4 后端打包

```bash
cd backend
mvn -DskipTests package
```

产物：

```text
backend/target/loan-crm-0.1.0.jar
```

## 7. Live2D 目录说明

运行时真正使用的目录有两个：

1. 开发模式：
`frontend/pc/public/live2d`

2. 后端托管模式：
`backend/src/main/resources/static/live2d`

根目录这个：

`live2d/`

当前只是原始资源备份，不是运行时依赖目录。确认不再需要备份后，可以删除。

## 8. 文档目录说明

`docs/` 下常用文档：

- `demo-guide.md`
  演示和角色操作说明

- `api.md`
  API 接口说明

- `backend-permissions.md`
  后端权限规则说明

- `environment.md`
  环境准备说明

- `project-structure.md`
  当前这份结构说明文档

## 9. 一句话总结

这个项目现在的核心结构是：

- 前端用 Vue 3 分成 PC 和移动端
- 后端用 Spring Boot 统一承接业务与权限
- 数据默认写入持久化 H2 文件库
- Live2D 和图表都已经做了二次进入的重建处理
- 移动端和 PC 端现在读写的是同一套后端持久化数据
