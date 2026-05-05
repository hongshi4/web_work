# Vue3 入门和本项目需要掌握的内容

## 需要准备什么

1. Node.js 和 npm
   - 本机已有 Node.js `v24.14.1`、`npm.cmd 11.11.0`。
   - PowerShell 可能禁止 `npm.ps1`，所以命令里使用 `npm.cmd`。

2. VS Code 插件
   - Vue - Official：识别 `.vue` 单文件组件。
   - JavaScript and TypeScript Nightly 可选。

3. 前端包
   - `vue`：Vue3 核心库。
   - `vite`：开发服务器和打包工具。
   - `@vitejs/plugin-vue`：让 Vite 识别 `.vue` 文件。
   - 后续可加 `vue-router`、`pinia`、`element-plus`、`echarts`。

## 本项目 Vue3 工程在哪里

- PC 端：`frontend/pc`
- 移动端：`frontend/mobile`

启动：

```powershell
cd frontend\pc
npm.cmd install
npm.cmd run dev
```

```powershell
cd frontend\mobile
npm.cmd install
npm.cmd run dev
```

## 你需要掌握的 Vue3 原理

1. 组件
   - 一个 `.vue` 文件就是一个组件。
   - 组件通常由 `<script setup>`、`<template>`、`<style>` 三部分组成。

2. 响应式数据
   - `ref()` 适合保存一个简单值，例如当前菜单。
   - `reactive()` 适合保存对象，例如客户表单、页面状态。
   - 数据变化后，页面会自动刷新。

3. 模板语法
   - `{{ value }}` 显示数据。
   - `v-model` 绑定输入框和表单。
   - `v-for` 循环列表。
   - `v-if` 控制显示隐藏。
   - `@click`、`@submit.prevent` 绑定事件。

4. 计算属性
   - `computed()` 用于从已有数据派生新数据。
   - 例如从所有用户中过滤销售代表，从所有客户中过滤当前销售的客户。

5. 生命周期
   - `onMounted()` 表示组件加载完成后执行。
   - 本项目用它在页面打开时请求 `/api/bootstrap`。

6. 前后端交互
   - 前端使用 `fetch()` 调 Spring Boot API。
   - 开发期 Vite 把 `/api` 代理到 `http://localhost:8080`。
   - 这样前端访问 `/api/customers` 就等于访问后端。
   - 如果 Vite 控制台出现 `ECONNREFUSED`，说明 `localhost:8080` 上的 Spring Boot 后端没有启动。

7. 打包部署
   - `npm.cmd run build` 会生成 `dist` 目录。
   - 可以把 `dist` 部署到 Nginx，也可以复制到 Spring Boot 的静态资源目录。

## 运行本项目时先不用掌握的内容

- Vue Router：多页面路由，后续页面多了再加。
- Pinia：全局状态管理，后续角色权限和菜单复杂后再加。
- TypeScript：正式项目建议使用，但你刚开始可以先用 JavaScript 版理解 Vue。
- Element Plus：PC 端 UI 组件库，后续可以替换当前手写表格和表单。

## 建议学习顺序

1. 先看 `frontend/mobile/src/App.vue`，它功能少，最容易理解。
2. 再看 `frontend/pc/src/App.vue`，理解列表、表单、统计和操作按钮。
3. 对照 `docs/api.md`，看每个按钮调用了哪个后端接口。
4. 最后学习如何把重复逻辑拆成组件。
