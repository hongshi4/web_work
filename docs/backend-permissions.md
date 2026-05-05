# 后端接口级权限说明

本文说明当前项目已经实现的“后端接口级权限”规则。它和前端按钮显示不是一回事：前端只负责界面呈现，真正的放行或拒绝由后端接口判断。

## 1. 当前鉴权方式

- 登录成功后，后端返回 `token`
- PC 端和移动端后续请求会携带：

```http
Authorization: Bearer <token>
```

- 后端按 `token -> 用户 -> 角色 -> 数据范围` 做校验

未登录或 token 失效时：

- 返回 `401 Unauthorized`

角色没有操作权限时：

- 返回 `403 Forbidden`

## 2. 数据范围规则

### 超级管理员 `SUPER_ADMIN`

- 可查看全公司数据
- 可切换任意“数据视角”
- 可执行所有业务操作

### 总经理 `GENERAL_MANAGER`

- 可查看全公司数据
- 不可切换为其他账号视角
- 可执行管理类动作：
  - 执行公海规则
  - 手动投入公海
  - 客户迁移
  - 客户批注

### 战区总监 `WAR_DIRECTOR`

- 仅可查看本战区数据
- 只读

### 部门经理 `DEPARTMENT_MANAGER`

- 仅可查看本部门数据
- 可执行本部门管理类动作：
  - 客户批注
  - 手动投入公海
  - 在本部门销售之间迁移客户

### 销售代表 `SALES_REP`

- 仅可查看自己名下客户、合同、业绩
- 可查看公海客户
- 可执行：
  - 客户查重
  - 新增客户
  - 新增洽谈记录
  - 新增贷款意向
  - 签约
  - 送金融
  - 填写工作日志
  - 领取公海客户

### 金融部经理 `FINANCE_MANAGER`

- 可查看金融审核、合同、客户、业绩统计
- 只读

### 金融专员 `FINANCE_SPECIALIST`

- 可查看金融审核、合同、客户、业绩统计
- 可执行：
  - 金融审核
  - 银行审批回执录入
  - 放款登记

说明：金融专员只能处理分配给自己的金融进件；超级管理员不受此限制。

### 会计 `ACCOUNTANT`

- 可查看合同、客户、业绩统计
- 可执行：
  - 服务费收款登记

## 3. 已收口的关键接口

以下接口已经做了后端权限控制：

- `GET /api/bootstrap`
- `GET /api/customers`
- `GET /api/customers/check`
- `POST /api/customers`
- `POST /api/customers/{id}/negotiations`
- `POST /api/customers/{id}/intentions`
- `POST /api/customers/{id}/notes`
- `POST /api/customers/{id}/move-to-pool`
- `POST /api/contracts`
- `POST /api/contracts/{id}/submit-finance`
- `POST /api/finance/audits`
- `POST /api/finance/disbursements`
- `POST /api/service-fees`
- `POST /api/work-logs`
- `POST /api/transfers`
- `POST /api/pool/auto-transfer`
- `POST /api/pool/claim`
- `GET /api/reports/performance`

## 4. 这样做的直接好处

- 前端隐藏按钮不再是“唯一防线”
- 即使用 Postman、浏览器控制台或脚本直调接口，也会被后端拦住
- PC 端、移动端、以后的小程序或第三方端可以共用同一套权限规则
- 演示时更稳定，不会出现“界面看起来没权限，但接口居然能调”的情况

## 5. 当前实现说明

当前版本采用的是“项目内轻量 token + 服务层权限校验”方案，适合本项目原型与课程演示。

如果后续要继续升级到更正式的企业方案，推荐下一步演进为：

- `Spring Security`
- `JWT`
- 统一异常返回
- 按钮级权限码
- 数据导出权限
