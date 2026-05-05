<script setup>
import { computed, onMounted, reactive, ref } from "vue";

const state = reactive({
  actorId: "",
  actor: {},
  users: [],
  departments: [],
  warZones: [],
  dashboard: {},
  customers: [],
  publicPool: [],
  reports: []
});

const auth = reactive({
  mode: "login",
  user: JSON.parse(localStorage.getItem("dfw_mobile_user") || "null"),
  token: localStorage.getItem("dfw_mobile_token") || "",
  captchaId: "",
  captchaImage: "",
  options: { roles: [], departments: [], warZones: [] },
  error: "",
  message: ""
});

const loginForm = reactive({ loginName: "rep-1-a", password: "123456", captchaCode: "" });
const registerForm = reactive({
  name: "",
  loginName: "",
  password: "",
  role: "SALES_REP",
  departmentId: "dept-1",
  warZoneId: "wz-east",
  captchaCode: ""
});
const customerForm = reactive({
  type: "个人",
  name: "",
  phone: "",
  idNo: "",
  companyName: "",
  licenseNo: "",
  ownerId: "",
  loanIntentAmount: "",
  loanPurpose: ""
});
const logForm = reactive({ callCount: "", validCallCount: "", intentionCustomerCount: "", meetingCustomerCount: "", note: "" });
const checkKeyword = ref("");
const checkResult = ref("");
const ui = reactive({
  active: "customers"
});

const tabs = [
  { key: "customers", label: "客户管理" },
  { key: "logs", label: "日志记录" },
  { key: "mine", label: "我的" }
];

const isSalesOperator = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const salesReps = computed(() => state.users.filter(user => user.role === "SALES_REP"));
const myCustomers = computed(() => {
  const items = state.customers.filter(customer => customer.status !== "公海");
  if (auth.user?.role === "SALES_REP") {
    return items.filter(customer => customer.ownerId === state.actor.id);
  }
  return items;
});
const myReport = computed(() => state.reports.find(item => item.repId === state.actor.id) || {});

function ensureDefaultOwner() {
  if (auth.user?.role === "SUPER_ADMIN") {
    if (!customerForm.ownerId && salesReps.value.length) {
      customerForm.ownerId = salesReps.value[0].id;
    }
    return;
  }
  customerForm.ownerId = state.actor.id || "";
}

async function api(path, options = {}) {
  const headers = {
    ...(options.headers || {})
  };
  if (!(options.body instanceof FormData)) {
    headers["content-type"] = headers["content-type"] || "application/json";
  }
  if (auth.token) {
    headers.Authorization = `Bearer ${auth.token}`;
  }
  const response = await fetch(path, { ...options, headers });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401) {
      localStorage.removeItem("dfw_mobile_user");
      localStorage.removeItem("dfw_mobile_token");
      auth.user = null;
      auth.token = "";
    }
    throw new Error(payload.message || payload.error || response.statusText);
  }
  return payload;
}

async function refreshCaptcha() {
  const data = await api("/api/auth/captcha");
  auth.captchaId = data.captchaId;
  auth.captchaImage = data.image;
  loginForm.captchaCode = "";
  registerForm.captchaCode = "";
}

async function loadOptions() {
  auth.options = await api("/api/auth/options");
}

async function login() {
  auth.error = "";
  try {
    const data = await api("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({ ...loginForm, captchaId: auth.captchaId })
    });
    auth.user = data.user;
    auth.token = data.token;
    localStorage.setItem("dfw_mobile_user", JSON.stringify(data.user));
    localStorage.setItem("dfw_mobile_token", data.token);
    await load(data.user.id);
  } catch (error) {
    auth.error = error.message;
    await refreshCaptcha();
  }
}

async function register() {
  auth.error = "";
  auth.message = "";
  try {
    await api("/api/auth/register", {
      method: "POST",
      body: JSON.stringify({ ...registerForm, captchaId: auth.captchaId })
    });
    auth.mode = "login";
    auth.message = "注册成功，请登录";
    loginForm.loginName = registerForm.loginName;
    loginForm.password = registerForm.password;
    await refreshCaptcha();
  } catch (error) {
    auth.error = error.message;
    await refreshCaptcha();
  }
}

function logout() {
  localStorage.removeItem("dfw_mobile_user");
  localStorage.removeItem("dfw_mobile_token");
  auth.user = null;
  auth.token = "";
  refreshCaptcha();
}

async function load(actorId = auth.user?.id || "u-rep-1-a") {
  const data = await api(`/api/bootstrap?actorId=${encodeURIComponent(actorId)}`);
  Object.assign(state, data, { actorId: data.actor.id });
  ensureDefaultOwner();
}

function yuan(value) {
  return Number(value || 0).toLocaleString("zh-CN", { style: "currency", currency: "CNY", maximumFractionDigits: 0 });
}

function today() {
  return new Date().toISOString().slice(0, 10);
}

function deptChanged() {
  const dept = auth.options.departments.find(item => item.id === registerForm.departmentId);
  if (dept) registerForm.warZoneId = dept.warZoneId;
}

async function createCustomer() {
  const ownerId = auth.user?.role === "SUPER_ADMIN" ? customerForm.ownerId : state.actor.id;
  await api("/api/customers", { method: "POST", body: JSON.stringify({ ...customerForm, ownerId }) });
  Object.assign(customerForm, {
    type: "个人",
    name: "",
    phone: "",
    idNo: "",
    companyName: "",
    licenseNo: "",
    ownerId: "",
    loanIntentAmount: "",
    loanPurpose: ""
  });
  ensureDefaultOwner();
  await load();
}

async function submitLog() {
  await api("/api/work-logs", { method: "POST", body: JSON.stringify({ ...logForm, repId: state.actor.id, date: today() }) });
  Object.assign(logForm, { callCount: "", validCallCount: "", intentionCustomerCount: "", meetingCustomerCount: "", note: "" });
  await load();
}

async function checkCustomer() {
  if (!checkKeyword.value.trim()) {
    checkResult.value = "请输入手机号或身份证号";
    return;
  }
  const result = await api(`/api/customers/check?keyword=${encodeURIComponent(checkKeyword.value.trim())}`);
  checkResult.value = result.exists
    ? result.matches.map(item => `${item.name} ${item.phone} ${item.ownerName}`).join("；")
    : "未发现重复客户";
}

async function addNegotiation(customer) {
  const summary = window.prompt("跟进内容");
  if (!summary) return;
  await api(`/api/customers/${customer.id}/negotiations`, { method: "POST", body: JSON.stringify({ actorId: state.actor.id, summary }) });
  await load();
}

async function addIntention(customer) {
  const amount = window.prompt("贷款意向金额");
  if (!amount) return;
  await api(`/api/customers/${customer.id}/intentions`, { method: "POST", body: JSON.stringify({ actorId: state.actor.id, amount }) });
  await load();
}

async function sign(customer) {
  const amount = window.prompt("合同金额");
  if (!amount) return;
  await api("/api/contracts", { method: "POST", body: JSON.stringify({ customerId: customer.id, amount }) });
  await load();
}

async function claim(customer) {
  await api("/api/pool/claim", { method: "POST", body: JSON.stringify({ customerId: customer.id, repId: state.actor.id }) });
  await load();
}

onMounted(async () => {
  await Promise.all([loadOptions(), refreshCaptcha()]);
  if (auth.user) await load(auth.user.id);
});
</script>

<template>
  <section v-if="!auth.user" class="auth-page">
    <div class="auth-hero">
      <img class="auth-logo" src="/logo.png" alt="大富翁金融服务">
      <span>大富翁金融服务</span>
      <h1>销售移动工作台</h1>
      <p>客户查重、录入、跟进、公海领取和工作日志都在手机上完成。</p>
    </div>

    <div class="auth-card">
      <div class="tabs">
        <button :class="{ active: auth.mode === 'login' }" @click="auth.mode = 'login'; auth.error = ''">登录</button>
        <button :class="{ active: auth.mode === 'register' }" @click="auth.mode = 'register'; auth.error = ''">注册</button>
      </div>

      <form v-if="auth.mode === 'login'" class="stack" @submit.prevent="login">
        <input v-model="loginForm.loginName" placeholder="账号" required>
        <input v-model="loginForm.password" type="password" placeholder="密码" required>
        <div class="captcha-row">
          <input v-model="loginForm.captchaCode" placeholder="验证码" required>
          <button type="button" class="captcha" v-html="auth.captchaImage" @click="refreshCaptcha"></button>
        </div>
        <p class="hint">默认销售账号：rep-1-a / 123456</p>
        <p v-if="auth.error" class="error">{{ auth.error }}</p>
        <p v-if="auth.message" class="success">{{ auth.message }}</p>
        <button class="primary">进入移动端</button>
      </form>

      <form v-else class="stack" @submit.prevent="register">
        <input v-model="registerForm.name" placeholder="姓名" required>
        <input v-model="registerForm.loginName" placeholder="账号" required>
        <input v-model="registerForm.password" type="password" placeholder="密码" required>
        <select v-model="registerForm.role">
          <option v-for="role in auth.options.roles" :key="role.value" :value="role.value">{{ role.label }}</option>
        </select>
        <select v-if="['SALES_REP','DEPARTMENT_MANAGER'].includes(registerForm.role)" v-model="registerForm.departmentId" @change="deptChanged">
          <option v-for="dept in auth.options.departments" :key="dept.id" :value="dept.id">{{ dept.name }}</option>
        </select>
        <select v-if="registerForm.role === 'WAR_DIRECTOR'" v-model="registerForm.warZoneId">
          <option v-for="zone in auth.options.warZones" :key="zone.id" :value="zone.id">{{ zone.name }}</option>
        </select>
        <div class="captcha-row">
          <input v-model="registerForm.captchaCode" placeholder="验证码" required>
          <button type="button" class="captcha" v-html="auth.captchaImage" @click="refreshCaptcha"></button>
        </div>
        <p v-if="auth.error" class="error">{{ auth.error }}</p>
        <button class="primary">创建账号</button>
      </form>
    </div>
  </section>

  <template v-else>
    <header class="head">
      <div class="mobile-brand">
        <img src="/logo.png" alt="大富翁金融服务">
        <div>
          <strong>大富翁金融服务</strong>
          <span>{{ auth.user.name }} · {{ auth.user.roleName }}</span>
        </div>
      </div>
      <button @click="logout">退出</button>
    </header>

    <main>
      <template v-if="ui.active === 'customers'">
        <section v-if="!isSalesOperator" class="panel">
          <h1>移动端说明</h1>
          <p>当前角色可以查看移动端数据概览，客户录入、查重、跟进、签约、公海领取等销售动作仅对超级管理员和销售代表开放。</p>
        </section>

        <section v-if="isSalesOperator" class="panel">
          <h1>新增客户</h1>
          <form class="stack" @submit.prevent="createCustomer">
            <select v-model="customerForm.type"><option>个人</option><option>企业</option></select>
            <select v-if="auth.user?.role === 'SUPER_ADMIN'" v-model="customerForm.ownerId" required>
              <option v-for="rep in salesReps" :key="rep.id" :value="rep.id">{{ rep.name }} / {{ rep.departmentName || rep.departmentId }}</option>
            </select>
            <input v-model="customerForm.name" required placeholder="客户姓名">
            <input v-model="customerForm.phone" required placeholder="联系电话">
            <input v-model="customerForm.idNo" :required="customerForm.type === '个人'" placeholder="身份证号">
            <input v-model="customerForm.companyName" :required="customerForm.type === '企业'" placeholder="企业名称">
            <input v-model="customerForm.licenseNo" :required="customerForm.type === '企业'" placeholder="营业执照号 / 统一社会信用代码">
            <input v-model="customerForm.loanIntentAmount" type="number" min="0" placeholder="贷款意向金额">
            <input v-model="customerForm.loanPurpose" placeholder="贷款用途">
            <button class="primary">保存客户</button>
          </form>
        </section>

        <section v-if="isSalesOperator" class="panel">
          <h1>客户查重</h1>
          <div class="row">
            <input v-model="checkKeyword" placeholder="手机号 / 身份证号">
            <button @click="checkCustomer">查询</button>
          </div>
          <p v-if="checkResult">{{ checkResult }}</p>
        </section>

        <section class="panel">
          <h1>我的客户</h1>
          <article v-for="customer in myCustomers" :key="customer.id" class="card">
            <div class="card-head">
              <strong>{{ customer.name }}</strong>
              <span>{{ customer.status }}</span>
            </div>
            <p>{{ customer.phone }} {{ customer.companyName }}</p>
            <div v-if="isSalesOperator" class="actions">
              <button @click="addNegotiation(customer)">跟进</button>
              <button @click="addIntention(customer)">意向</button>
              <button @click="sign(customer)">签约</button>
            </div>
          </article>
        </section>

        <section class="panel">
          <h1>公海客户</h1>
          <article v-for="customer in state.publicPool" :key="customer.id" class="card">
            <div class="card-head">
              <strong>{{ customer.name }}</strong>
              <span>公海</span>
            </div>
            <p>{{ customer.phone }} {{ customer.companyName }}</p>
            <p>{{ customer.poolReason || "可领取" }}</p>
            <button v-if="isSalesOperator" class="primary" @click="claim(customer)">领取</button>
          </article>
        </section>
      </template>

      <template v-if="ui.active === 'logs'">
        <section v-if="isSalesOperator" class="panel">
          <h1>工作日志</h1>
          <form class="grid2" @submit.prevent="submitLog">
            <input v-model="logForm.callCount" type="number" min="0" placeholder="电话数">
            <input v-model="logForm.validCallCount" type="number" min="0" placeholder="有效电话">
            <input v-model="logForm.intentionCustomerCount" type="number" min="0" placeholder="意向客户">
            <input v-model="logForm.meetingCustomerCount" type="number" min="0" placeholder="面谈客户">
            <textarea v-model="logForm.note" placeholder="备注"></textarea>
            <button class="primary">提交日志</button>
          </form>
        </section>
        <section v-else class="panel">
          <h1>日志记录</h1>
          <p>当前角色只查看移动端数据，不提交销售工作日志。</p>
        </section>
      </template>

      <template v-if="ui.active === 'mine'">
        <section class="panel profile-card">
          <h1>我的</h1>
          <strong>{{ auth.user.name }}</strong>
          <p>{{ auth.user.roleName }} · {{ state.actor.departmentName || state.actor.warZoneName || "全局视角" }}</p>
        </section>
        <section class="panel metrics">
          <div><span>客户</span><strong>{{ myReport.customerCount || state.dashboard.customerCount || 0 }}</strong></div>
          <div><span>合同</span><strong>{{ yuan(myReport.contractAmount || state.dashboard.contractAmount) }}</strong></div>
          <div><span>放款</span><strong>{{ yuan(myReport.disbursedAmount || state.dashboard.disbursedAmount) }}</strong></div>
          <div><span>提成</span><strong>{{ yuan(myReport.commission || 0) }}</strong></div>
        </section>
        <button class="primary" @click="logout">退出登录</button>
      </template>
    </main>

    <nav class="bottom-tabs">
      <button v-for="tab in tabs" :key="tab.key" :class="{ active: ui.active === tab.key }" @click="ui.active = tab.key">
        {{ tab.label }}
      </button>
    </nav>
  </template>
</template>
