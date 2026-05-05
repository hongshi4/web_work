# Vue3 前端工程

这里放正式前端项目：

- `pc`：PC 管理端，面向总经理、战区总监、部门经理、金融部、会计、管理员。
- `mobile`：移动销售端，面向销售代表。

两个前端都通过 Vite 启动，开发时会把 `/api` 代理到 Spring Boot 后端 `http://localhost:8080`。

## 安装依赖

```powershell
npm.cmd install
```

上面的命令在项目根目录执行，会通过 npm workspace 同时安装 PC 端和移动端依赖。你也可以进入 `frontend\pc` 或 `frontend\mobile` 单独执行 `npm.cmd install`。

## 启动

先启动后端，再启动前端：

```powershell
npm.cmd run dev:pc
```

```powershell
npm.cmd run dev:mobile
```

默认地址：

- PC 端：`http://localhost:5173`
- 移动端：`http://localhost:5174`
