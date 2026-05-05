# API 清单

基础地址：`/api`

## 基础

- `GET /health`：健康检查。
- `GET /bootstrap?actorId=u-gm`：一次性加载页面需要的组织、客户、合同、金融、收费、报表数据。

## 认证

- `GET /auth/captcha`：生成验证码，返回 `captchaId` 和 SVG 图片。
- `GET /auth/options`：注册页使用的角色、部门、战区选项。
- `POST /auth/login`：账号密码和验证码登录。
- `POST /auth/register`：注册账号，可选择销售代表、部门经理、战区总监、金融、会计、超级管理员等身份。

登录示例：

```json
{
  "loginName": "admin",
  "password": "123456",
  "captchaId": "captcha_xxxxxxxx",
  "captchaCode": "1234"
}
```

## 客户

- `GET /customers?actorId=u-gm&keyword=&status=`：客户列表。
- `GET /customers/check?keyword=13800010001`：客户查重。
- `POST /customers`：新增客户。
- `POST /customers/{customerId}/negotiations`：新增洽谈记录。
- `POST /customers/{customerId}/intentions`：新增贷款意向。
- `POST /customers/{customerId}/notes`：新增客户批注。

新增客户示例：

```json
{
  "type": "企业",
  "name": "赵磊",
  "phone": "13800018888",
  "companyName": "杭州某某科技有限公司",
  "licenseNo": "91330100TEST0001",
  "ownerId": "u-rep-1-a",
  "loanIntentAmount": 600000
}
```

## 合同

- `POST /contracts`：签署合同。
- `POST /contracts/{contractId}/submit-finance`：合同提交金融部。

签约示例：

```json
{
  "customerId": "cust-001",
  "amount": 300000,
  "attachments": [
    { "name": "身份证", "type": "id-card", "url": "/uploads/id-card.png" }
  ]
}
```

## 金融

- `POST /finance/audits`：记录金融审核。
- `POST /finance/disbursements`：记录银行放款结果。

放款示例：

```json
{
  "caseId": "case-001",
  "approvedAmount": 280000,
  "bankRef": "BNK20260429001"
}
```

## 财务

- `POST /service-fees`：记录服务费收款。

## 日志

- `POST /work-logs`：记录销售工作日志。

## 客户迁移与公海

- `POST /transfers`：客户迁移到指定销售代表。
- `POST /pool/auto-transfer`：执行超期未签约客户进入公海规则。
- `POST /pool/claim`：销售代表领取公海客户。

## 报表

- `GET /reports/performance?actorId=u-gm`：销售业绩统计。
