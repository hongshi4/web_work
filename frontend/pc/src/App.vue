<script setup>
import * as echarts from "echarts";
import html2canvas from "html2canvas";
import "jspdf/dist/jspdf.umd.min.js";
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";

const TOKEN_KEY = "dfw_token";
const USER_KEY = "dfw_user";

const state = reactive({
  actorId: "",
  actor: {},
  users: [],
  warZones: [],
  departments: [],
  products: [],
  banks: [],
  dashboard: {},
  customers: [],
  publicPool: [],
  intentions: [],
  negotiations: [],
  contracts: [],
  financeCases: [],
  serviceFees: [],
  workLogs: [],
  transfers: [],
  reports: []
});

const auth = reactive({
  mode: "login",
  token: localStorage.getItem(TOKEN_KEY) || "",
  user: readStoredUser(),
  captchaId: "",
  captchaImage: "",
  error: "",
  message: "",
  options: {
    roles: [],
    departments: [],
    warZones: []
  }
});

const ui = reactive({
  active: "dashboard",
  checkKeyword: "",
  checkResult: ""
});

const digital = reactive({
  question: "",
  loading: false,
  error: "",
  avatarState: "idle",
  speaking: false,
  messages: [
    {
      role: "assistant",
      content: "你好，我是数字客户助手。可以问我客户查重、合同上传、金融审核、服务费、公海规则或移动端使用问题。"
    }
  ]
});

const live2dCanvasRef = ref(null);
const live2dInstance = ref(null);
const live2d = reactive({
  ready: false,
  loading: false,
  error: ""
});

const digitalSpeech = reactive({
  text: "",
  draft: "",
  lipSyncValue: 0
});

let digitalSpeechFrame = 0;
let digitalSpeechStartedAt = 0;
let digitalSpeechDuration = 0;
let digitalUtterance = null;
let digitalFallbackTimer = 0;

const SPEAKING_MOUTH_MIN = 0.48;
const SPEAKING_MOUTH_MAX = 0.92;
const SPEAKING_MOUTH_FREQUENCY = 3;

const customerForm = reactive({
  type: "个人",
  name: "",
  phone: "",
  idNo: "",
  companyName: "",
  licenseNo: "",
  source: "电话开发",
  ownerId: "",
  loanIntentAmount: "",
  loanPurpose: ""
});

const loginForm = reactive({
  loginName: "admin",
  password: "123456",
  captchaCode: ""
});

const registerForm = reactive({
  name: "",
  loginName: "",
  password: "",
  role: "SALES_REP",
  departmentId: "dept-1",
  warZoneId: "wz-east",
  captchaCode: ""
});

const negotiationForm = reactive({
  method: "电话",
  result: "有效沟通",
  summary: "",
  nextAt: ""
});

const intentionForm = reactive({
  amount: "",
  purpose: "",
  probability: 70,
  expectedDate: "",
  status: "跟进中"
});

const signForm = reactive({
  contractNo: "",
  amount: "",
  files: []
});

const contractUpload = reactive({
  files: [],
  uploading: false,
  message: ""
});

const submitFinanceForm = reactive({
  specialistId: "",
  productId: "",
  bankId: ""
});

const feeForm = reactive({
  amount: "",
  phase: "签约首付",
  method: "银行转账",
  remark: ""
});

const auditForm = reactive({
  specialistId: "",
  productId: "",
  bankId: "",
  step: "资料初审",
  result: "通过",
  nextStatus: "银行审批中",
  comment: ""
});

const disburseForm = reactive({
  approvedAmount: "",
  bankRef: ""
});

const poolForm = reactive({
  reason: "部门经理手动投入公海"
});

const noteForm = reactive({
  content: ""
});

const modal = reactive({
  customerDetail: false,
  contractDetail: false,
  negotiation: false,
  intention: false,
  sign: false,
  submitFinance: false,
  fee: false,
  audit: false,
  disburse: false,
  pool: false,
  note: false
});

const selectedCustomer = ref(null);
const selectedContract = ref(null);
const selectedFinanceCase = ref(null);
const contractMasked = ref(false);
const signAttachmentInputRef = ref(null);
const contractAttachmentInputRef = ref(null);
const dashboardPipelineChartRef = ref(null);
const dashboardFeeChartRef = ref(null);
const performanceChartRef = ref(null);
const warZoneChartRef = ref(null);

let dashboardPipelineChart;
let dashboardFeeChart;
let performanceChart;
let warZoneChart;
let live2dCanvasEl = null;
let visualRefreshFrame = 0;

const navItems = [
  { key: "dashboard", label: "业务总览" },
  { key: "customers", label: "客户管理" },
  { key: "contracts", label: "合同管理" },
  { key: "finance", label: "金融审核" },
  { key: "reports", label: "业绩统计" },
  { key: "digitalCustomer", label: "数字客户" }
];

const sourceOptions = ["电话开发", "转介绍", "门店来访", "渠道合作", "老客户续贷"];
const negotiationMethods = ["电话", "面谈", "微信", "转介绍", "其他"];
const negotiationResults = ["有效沟通", "待补资料", "待面谈", "继续跟进", "暂缓"];
const intentionStatuses = ["跟进中", "高意向", "待签约", "暂缓"];
const financeSteps = ["资料初审", "产品匹配", "银行审批回执"];
const financeResults = ["通过", "拒绝"];
const feePhases = ["签约首付", "放款尾款", "补收服务费"];
const feeMethods = ["银行转账", "现金", "微信", "支付宝"];

const salesReps = computed(() => state.users.filter(user => user.role === "SALES_REP"));
const financeSpecialists = computed(() =>
  state.users.filter(user => user.role === "FINANCE_SPECIALIST")
);
const actorOptions = computed(() =>
  state.users.map(user => ({
    value: user.id,
    label: `${user.id} · ${user.name} · ${user.roleName}`
  }))
);

const isSuperAdmin = computed(() => auth.user?.role === "SUPER_ADMIN");
const canSwitchActor = computed(() => auth.user?.role === "SUPER_ADMIN");
const canCheckCustomer = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const canCreateCustomer = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const canTrackCustomer = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const canMoveToPool = computed(() =>
  ["SUPER_ADMIN", "GENERAL_MANAGER", "DEPARTMENT_MANAGER"].includes(auth.user?.role || "")
);
const canAddCustomerNote = computed(() =>
  ["SUPER_ADMIN", "GENERAL_MANAGER", "DEPARTMENT_MANAGER"].includes(auth.user?.role || "")
);
const canClaimPool = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const canSubmitFinance = computed(() => ["SUPER_ADMIN", "SALES_REP"].includes(auth.user?.role || ""));
const canCollectFee = computed(() => ["SUPER_ADMIN", "ACCOUNTANT"].includes(auth.user?.role || ""));
const canAuditFinance = computed(() => ["SUPER_ADMIN", "FINANCE_SPECIALIST"].includes(auth.user?.role || ""));
const canExecutePoolRule = computed(() => ["SUPER_ADMIN", "GENERAL_MANAGER"].includes(auth.user?.role || ""));
const visibleCustomers = computed(() => state.customers.filter(customer => customer.status !== "公海"));
const customerNegotiations = computed(() =>
  selectedCustomer.value
    ? state.negotiations.filter(item => item.customerId === selectedCustomer.value.id)
    : []
);
const customerIntentions = computed(() =>
  selectedCustomer.value
    ? state.intentions.filter(item => item.customerId === selectedCustomer.value.id)
    : []
);
const customerComments = computed(() => selectedCustomer.value?.comments || []);
const financePendingCount = computed(() =>
  state.financeCases.filter(item => !["已放款", "拒绝"].includes(item.status)).length
);
const financeDisbursedCount = computed(() =>
  state.financeCases.filter(item => item.status === "已放款").length
);
const dashboardPipeline = computed(() => {
  const financingStatuses = ["已提交金融", "金融审核", "银行审批中", "待放款"];
  const activeCustomerCount = Number(state.dashboard.activeCustomerCount ?? visibleCustomers.value.length);
  return [
    { name: "在跟进客户", value: activeCustomerCount },
    { name: "意向客户", value: visibleCustomers.value.filter(customer => customer.status === "意向").length },
    { name: "已签约", value: state.contracts.length },
    { name: "金融推进", value: state.financeCases.filter(item => financingStatuses.includes(item.status)).length },
    { name: "已放款", value: financeDisbursedCount.value }
  ];
});
const serviceFeeProgress = computed(() => {
  const expected = state.contracts.reduce((sum, contract) => sum + Number(contract.serviceFeeExpected || 0), 0);
  const received = state.contracts.reduce((sum, contract) => sum + Number(contract.serviceFeeReceived || 0), 0);
  return {
    expected,
    received,
    rate: expected ? Math.round((received / expected) * 100) : 0,
    outstanding: Math.max(expected - received, 0)
  };
});
const dashboardTodos = computed(() => {
  const pendingFinance = state.financeCases.filter(item => !["已放款", "拒绝"].includes(item.status)).length;
  const unpaidContracts = state.contracts.filter(contract => Number(contract.serviceFeeReceived || 0) < Number(contract.serviceFeeExpected || 0)).length;
  return [
    { label: "待处理金融进件", value: pendingFinance },
    { label: "服务费未结清合同", value: unpaidContracts },
    { label: "公海客户可领取", value: state.publicPool.length }
  ];
});
const recentContracts = computed(() =>
  [...state.contracts]
    .sort((a, b) => new Date(b.signedAt || 0) - new Date(a.signedAt || 0))
    .slice(0, 5)
);
const suggestedDigitalQuestions = [
  "客户查重现在按什么规则判断？",
  "纸质合同扫描件应该在哪里上传？",
  "金融进件被银行驳回后下一步怎么处理？"
];

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || "null");
  } catch {
    return null;
  }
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
  const response = await fetch(path, {
    ...options,
    headers
  });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      auth.token = "";
      auth.user = null;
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

async function loadAuthOptions() {
  auth.options = await api("/api/auth/options");
}

async function login() {
  auth.error = "";
  auth.message = "";
  try {
    const data = await api("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({
        ...loginForm,
        captchaId: auth.captchaId
      })
    });
    auth.token = data.token;
    auth.user = data.user;
    localStorage.setItem(TOKEN_KEY, data.token);
    localStorage.setItem(USER_KEY, JSON.stringify(data.user));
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
      body: JSON.stringify({
        ...registerForm,
        captchaId: auth.captchaId
      })
    });
    auth.message = "注册成功，请使用新账号登录。";
    auth.mode = "login";
    loginForm.loginName = registerForm.loginName;
    loginForm.password = registerForm.password;
    await refreshCaptcha();
  } catch (error) {
    auth.error = error.message;
    await refreshCaptcha();
  }
}

function logout() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  auth.token = "";
  auth.user = null;
  closeAllModals();
  refreshCaptcha();
}

async function load(actorId = state.actorId || auth.user?.id || "u-gm") {
  const data = await api(`/api/bootstrap?actorId=${encodeURIComponent(actorId)}`);
  Object.assign(state, data, { actorId: data.actor.id });
  ensureDefaultOwner();
  ensureFinanceSelections();
  refreshSelectedRecords();
  scheduleVisualRefresh();
}

function ensureDefaultOwner() {
  if (auth.user?.role === "SALES_REP") {
    customerForm.ownerId = auth.user.id;
    return;
  }
  if (!customerForm.ownerId && salesReps.value.length) {
    customerForm.ownerId = salesReps.value[0].id;
  }
}

function ensureFinanceSelections() {
  if (!submitFinanceForm.specialistId && financeSpecialists.value.length) {
    submitFinanceForm.specialistId = financeSpecialists.value[0].id;
  }
  if (!submitFinanceForm.productId && state.products.length) {
    submitFinanceForm.productId = state.products[0].id;
  }
  if (!submitFinanceForm.bankId && state.banks.length) {
    submitFinanceForm.bankId = state.banks[0].id;
  }
}

function refreshSelectedRecords() {
  if (selectedCustomer.value) {
    const customerId = selectedCustomer.value.id;
    selectedCustomer.value =
      state.customers.find(item => item.id === customerId)
      || state.publicPool.find(item => item.id === customerId)
      || selectedCustomer.value;
  }
  if (selectedContract.value) {
    const contractId = selectedContract.value.id;
    selectedContract.value = state.contracts.find(item => item.id === contractId) || selectedContract.value;
  }
  if (selectedFinanceCase.value) {
    const caseId = selectedFinanceCase.value.id;
    selectedFinanceCase.value = state.financeCases.find(item => item.id === caseId) || selectedFinanceCase.value;
  }
}

function departmentChanged() {
  const department = auth.options.departments.find(item => item.id === registerForm.departmentId);
  if (department) {
    registerForm.warZoneId = department.warZoneId;
  }
}

function yuan(value) {
  return Number(value || 0).toLocaleString("zh-CN", {
    style: "currency",
    currency: "CNY",
    maximumFractionDigits: 0
  });
}

function shortDate(value) {
  return value ? new Date(value).toLocaleDateString("zh-CN") : "";
}

function shortDateTime(value) {
  return value ? new Date(value).toLocaleString("zh-CN") : "";
}

function fileSize(value) {
  const size = Number(value || 0);
  if (!size) return "";
  if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`;
  return `${(size / 1024 / 1024).toFixed(1)} MB`;
}

function byId(items, id) {
  return items.find(item => item.id === id) || {};
}

function statusClass(value = "") {
  if (["已签约", "已放款", "通过"].includes(value)) {
    return "ok";
  }
  if (value.includes("拒绝") || value.includes("驳回")) {
    return "bad";
  }
  if (["公海", "意向", "待审核", "已提交金融", "金融审核", "银行审批中", "待放款", "跟进中"].some(flag => value.includes(flag))) {
    return "warn";
  }
  return "";
}

async function checkCustomer() {
  if (!ui.checkKeyword.trim()) {
    ui.checkResult = "请输入手机号或身份证号。";
    return;
  }
  const result = await api(`/api/customers/check?keyword=${encodeURIComponent(ui.checkKeyword.trim())}`);
  ui.checkResult = result.exists
    ? `查到 ${result.matches.length} 条疑似重复客户：${result.matches.map(item => `${item.name} ${item.phone}`).join("；")}`
    : "未查到重复客户。";
}

function resetCustomerForm() {
  Object.assign(customerForm, {
    type: "个人",
    name: "",
    phone: "",
    idNo: "",
    companyName: "",
    licenseNo: "",
    source: "电话开发",
    loanIntentAmount: "",
    loanPurpose: ""
  });
  ensureDefaultOwner();
}

async function createCustomer() {
  await api("/api/customers", {
    method: "POST",
    body: JSON.stringify(customerForm)
  });
  resetCustomerForm();
  await load();
}

function latestIntentionAmount(customerId) {
  const items = state.intentions.filter(item => item.customerId === customerId);
  return items.length ? items[items.length - 1].amount : "";
}

function resetNegotiationForm() {
  Object.assign(negotiationForm, {
    method: "电话",
    result: "有效沟通",
    summary: "",
    nextAt: ""
  });
}

function openNegotiationModal(customer) {
  selectedCustomer.value = customer;
  resetNegotiationForm();
  modal.negotiation = true;
}

async function submitNegotiation() {
  await api(`/api/customers/${selectedCustomer.value.id}/negotiations`, {
    method: "POST",
    body: JSON.stringify({
      actorId: state.actor.id,
      ...negotiationForm
    })
  });
  modal.negotiation = false;
  await load();
}

function resetIntentionForm(customer) {
  Object.assign(intentionForm, {
    amount: latestIntentionAmount(customer.id) || "",
    purpose: "",
    probability: 70,
    expectedDate: "",
    status: "跟进中"
  });
}

function openIntentionModal(customer) {
  selectedCustomer.value = customer;
  resetIntentionForm(customer);
  modal.intention = true;
}

async function submitIntention() {
  await api(`/api/customers/${selectedCustomer.value.id}/intentions`, {
    method: "POST",
    body: JSON.stringify({
      actorId: state.actor.id,
      ...intentionForm
    })
  });
  modal.intention = false;
  await load();
}

function resetSignForm(customer) {
  Object.assign(signForm, {
    contractNo: "",
    amount: latestIntentionAmount(customer.id) || "",
    files: []
  });
  if (signAttachmentInputRef.value) {
    signAttachmentInputRef.value.value = "";
  }
}

function openSignModal(customer) {
  selectedCustomer.value = customer;
  resetSignForm(customer);
  modal.sign = true;
}

function setSignFiles(event) {
  signForm.files = Array.from(event.target.files || []);
}

function setContractUploadFiles(event) {
  contractUpload.files = Array.from(event.target.files || []);
  contractUpload.message = "";
}

async function uploadContractFiles(contractId, files) {
  if (!files.length) {
    return [];
  }
  const formData = new FormData();
  files.forEach(file => formData.append("files", file));
  const result = await api(`/api/contracts/${contractId}/attachments`, {
    method: "POST",
    body: formData
  });
  return result.items || [];
}

async function submitSignContract() {
  const result = await api("/api/contracts", {
    method: "POST",
    body: JSON.stringify({
      customerId: selectedCustomer.value.id,
      contractNo: signForm.contractNo,
      amount: signForm.amount
    })
  });
  if (signForm.files.length) {
    await uploadContractFiles(result.item.id, signForm.files);
  }
  modal.sign = false;
  await load();
}

function openCustomerDetail(customer) {
  selectedCustomer.value = customer;
  modal.customerDetail = true;
}

function openNoteModal(customer = selectedCustomer.value) {
  selectedCustomer.value = customer;
  noteForm.content = "";
  modal.note = true;
}

async function submitCustomerNote() {
  await api(`/api/customers/${selectedCustomer.value.id}/notes`, {
    method: "POST",
    body: JSON.stringify({
      actorId: state.actor.id,
      content: noteForm.content
    })
  });
  modal.note = false;
  noteForm.content = "";
  await load();
}

function openPoolModal(customer) {
  selectedCustomer.value = customer;
  poolForm.reason = "部门经理手动投入公海";
  modal.pool = true;
}

async function submitMoveToPool() {
  await api(`/api/customers/${selectedCustomer.value.id}/move-to-pool`, {
    method: "POST",
    body: JSON.stringify({
      actorId: state.actor.id,
      reason: poolForm.reason
    })
  });
  modal.pool = false;
  modal.customerDetail = false;
  await load();
}

async function autoPool() {
  const result = await api("/api/pool/auto-transfer", {
    method: "POST",
    body: JSON.stringify({
      actorId: state.actor.id
    })
  });
  await load();
  window.alert(`本次自动转入公海 ${result.moved.length} 个客户。`);
}

async function claimPoolCustomer(customer) {
  await api("/api/pool/claim", {
    method: "POST",
    body: JSON.stringify({
      customerId: customer.id,
      repId: state.actor.id
    })
  });
  await load();
}

function openContractDetail(contract, masked = false) {
  selectedContract.value = contract;
  contractMasked.value = masked;
  contractUpload.files = [];
  contractUpload.message = "";
  if (contractAttachmentInputRef.value) {
    contractAttachmentInputRef.value.value = "";
  }
  modal.contractDetail = true;
}

async function submitContractUpload() {
  if (!selectedContract.value || !contractUpload.files.length) {
    contractUpload.message = "请选择要上传的合同文件。";
    return;
  }
  contractUpload.uploading = true;
  contractUpload.message = "";
  try {
    const uploaded = await uploadContractFiles(selectedContract.value.id, contractUpload.files);
    contractUpload.files = [];
    if (contractAttachmentInputRef.value) {
      contractAttachmentInputRef.value.value = "";
    }
    contractUpload.message = `已上传 ${uploaded.length} 个合同文件。`;
    await load();
  } finally {
    contractUpload.uploading = false;
  }
}

function canSendFinance(contract) {
  return canSubmitFinance.value && !["已提交金融", "金融审核中", "银行审批中", "待放款", "已放款"].includes(contract.status);
}

function openSubmitFinanceModal(contract) {
  selectedContract.value = contract;
  ensureFinanceSelections();
  submitFinanceForm.specialistId = contract.specialistId || submitFinanceForm.specialistId;
  modal.submitFinance = true;
}

async function submitFinanceCase() {
  await api(`/api/contracts/${selectedContract.value.id}/submit-finance`, {
    method: "POST",
    body: JSON.stringify(submitFinanceForm)
  });
  modal.submitFinance = false;
  await load();
}

function openFeeModal(contract) {
  selectedContract.value = contract;
  const outstanding = Math.max(Number(contract.serviceFeeExpected || 0) - Number(contract.serviceFeeReceived || 0), 0);
  Object.assign(feeForm, {
    amount: outstanding ? String(outstanding) : "",
    phase: outstanding ? "放款尾款" : "签约首付",
    method: "银行转账",
    remark: ""
  });
  modal.fee = true;
}

async function submitFee() {
  await api("/api/service-fees", {
    method: "POST",
    body: JSON.stringify({
      contractId: selectedContract.value.id,
      accountantId: "u-accountant",
      ...feeForm
    })
  });
  modal.fee = false;
  await load();
}

function latestReview(item) {
  const reviews = item.reviews || [];
  return reviews.length
    ? reviews[reviews.length - 1].comment || reviews[reviews.length - 1].result
    : "暂无审核记录";
}

function bankApprovalApproved(item) {
  return (item.reviews || []).some(review => review.step === "银行审批回执" && review.result === "通过")
    || ["待放款", "已放款"].includes(item.status);
}

function syncAuditNextStatus() {
  if (auditForm.result === "拒绝") {
    auditForm.nextStatus = "审核驳回";
    return;
  }
  auditForm.nextStatus = auditForm.step === "银行审批回执" ? "待放款" : "银行审批中";
}

watch(() => [auditForm.step, auditForm.result], syncAuditNextStatus, { deep: true });

function openAuditModal(item) {
  selectedFinanceCase.value = item;
  Object.assign(auditForm, {
    specialistId: item.specialistId || financeSpecialists.value[0]?.id || "",
    productId: item.productId || state.products[0]?.id || "",
    bankId: item.bankId || state.banks[0]?.id || "",
    step: "资料初审",
    result: "通过",
    nextStatus: "银行审批中",
    comment: ""
  });
  syncAuditNextStatus();
  modal.audit = true;
}

async function submitAudit() {
  await api("/api/finance/audits", {
    method: "POST",
    body: JSON.stringify({
      caseId: selectedFinanceCase.value.id,
      actorId: state.actor.id,
      ...auditForm
    })
  });
  modal.audit = false;
  await load();
}

function canDisburseItem(item) {
  return canAuditFinance.value && !["已放款", "拒绝"].includes(item.status) && bankApprovalApproved(item);
}

function openDisburseModal(item) {
  selectedFinanceCase.value = item;
  const contract = byId(state.contracts, item.contractId);
  Object.assign(disburseForm, {
    approvedAmount: item.disbursement?.approvedAmount || contract.amount || "",
    bankRef: item.disbursement?.bankRef || ""
  });
  modal.disburse = true;
}

async function submitDisbursement() {
  await api("/api/finance/disbursements", {
    method: "POST",
    body: JSON.stringify({
      caseId: selectedFinanceCase.value.id,
      ...disburseForm
    })
  });
  modal.disburse = false;
  await load();
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll("\"", "&quot;")
    .replaceAll("'", "&#39;");
}

function blurSpan(value, masked) {
  return `<span class="${masked ? "sensitive-blur" : ""}">${escapeHtml(value || "未填写")}</span>`;
}

function contractPaperMarkup(contract, masked = false) {
  const attachments = (contract.attachments || [])
    .map(item => `<li>${escapeHtml(item.name)}${item.size ? ` · ${escapeHtml(fileSize(item.size))}` : ""}</li>`)
    .join("");
  return `
    <article class="contract-sheet">
      <div class="contract-watermark">${masked ? "脱敏合同预览" : "合同预览"}</div>
      <h1>大富翁金融服务合同</h1>
      <div class="contract-meta">合同编号：${escapeHtml(contract.contractNo)}</div>
      <div class="contract-row"><strong>客户姓名</strong><span>${escapeHtml(contract.customerName || "")}</span></div>
      <div class="contract-row"><strong>联系电话</strong><span>${blurSpan(contract.customerPhone, masked)}</span></div>
      <div class="contract-row"><strong>身份证号</strong><span>${blurSpan(contract.customerIdNo, masked)}</span></div>
      <div class="contract-row"><strong>客户类型</strong><span>${escapeHtml(contract.customerType || "未填写")}</span></div>
      <div class="contract-row"><strong>企业名称</strong><span>${escapeHtml(contract.companyName || "无")}</span></div>
      <div class="contract-row"><strong>营业执照号</strong><span>${blurSpan(contract.licenseNo, masked)}</span></div>
      <div class="contract-row"><strong>合同金额</strong><span>${escapeHtml(yuan(contract.amount))}</span></div>
      <div class="contract-row"><strong>应收服务费</strong><span>${escapeHtml(yuan(contract.serviceFeeExpected))}</span></div>
      <div class="contract-row"><strong>已收服务费</strong><span>${escapeHtml(yuan(contract.serviceFeeReceived))}</span></div>
      <div class="contract-row"><strong>签约日期</strong><span>${escapeHtml(shortDate(contract.signedAt))}</span></div>
      <div class="contract-row"><strong>归属销售</strong><span>${escapeHtml(contract.ownerName || "未分配")}</span></div>
      <p class="contract-text">甲乙双方基于贷款咨询与撮合服务达成合作，乙方负责根据客户经营、个人或企业资质情况协助推荐金融产品、整理送审资料并协调后续审批流程。合同中的敏感信息在脱敏视图中将以高斯模糊进行保护，用于内部展示和演示导出。</p>
      <section class="contract-attachments">
        <strong>合同附件</strong>
        <ul>${attachments || "<li>暂无附件</li>"}</ul>
      </section>
      <div class="contract-sign">
        <div>客户签字：__________</div>
        <div>公司签章：__________</div>
      </div>
    </article>
  `;
}

function downloadDataUrl(filename, dataUrl) {
  const link = document.createElement("a");
  link.href = dataUrl;
  link.download = filename;
  link.click();
}

async function exportContract(contract, masked, format) {
  const host = document.createElement("div");
  host.className = "export-host";
  host.innerHTML = contractPaperMarkup(contract, masked);
  document.body.appendChild(host);

  try {
    const target = host.firstElementChild;
    const canvas = await html2canvas(target, {
      scale: 2,
      backgroundColor: "#ffffff",
      useCORS: true
    });
    const baseName = `${contract.contractNo}-${masked ? "脱敏合同" : "合同"}`;

    if (format === "pdf") {
      const jsPdfApi = window.jspdf?.jsPDF;
      if (!jsPdfApi) {
        throw new Error("PDF 导出组件未加载完成");
      }
      const pdf = new jsPdfApi({
        orientation: canvas.width > canvas.height ? "landscape" : "portrait",
        unit: "px",
        format: [canvas.width, canvas.height]
      });
      pdf.addImage(canvas.toDataURL("image/png"), "PNG", 0, 0, canvas.width, canvas.height);
      pdf.save(`${baseName}.pdf`);
      return;
    }

    if (format === "jpg") {
      downloadDataUrl(`${baseName}.jpg`, canvas.toDataURL("image/jpeg", 0.95));
      return;
    }

    downloadDataUrl(`${baseName}.png`, canvas.toDataURL("image/png"));
  } finally {
    document.body.removeChild(host);
  }
}

function downloadAttachment(contract, attachment) {
  const link = document.createElement("a");
  link.href = attachment.dataUrl || attachment.url;
  link.download = `${contract.contractNo}-${attachment.name}`;
  link.click();
}

function loadPlainScript(src) {
  return new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[data-dfw-live2d="${src}"]`);
    if (existing) {
      if (existing.dataset.loaded === "true") {
        resolve();
        return;
      }
      existing.addEventListener("load", resolve, { once: true });
      existing.addEventListener("error", () => reject(new Error(`Live2D 脚本加载失败：${src}`)), { once: true });
      return;
    }

    const script = document.createElement("script");
    script.src = src;
    script.async = true;
    script.dataset.dfwLive2d = src;
    script.addEventListener("load", () => {
      script.dataset.loaded = "true";
      resolve();
    }, { once: true });
    script.addEventListener("error", () => reject(new Error(`Live2D 脚本加载失败：${src}`)), { once: true });
    document.body.appendChild(script);
  });
}

function cancelVisualRefresh() {
  if (!visualRefreshFrame) {
    return;
  }
  cancelAnimationFrame(visualRefreshFrame);
  visualRefreshFrame = 0;
}

function disposeChartInstance(chart) {
  if (!chart) {
    return undefined;
  }
  try {
    chart.dispose();
  } catch (error) {
    console.warn("Failed to dispose chart instance", error);
  }
  return undefined;
}

function ensureChartInstance(chart, element) {
  if (!element) {
    return disposeChartInstance(chart);
  }
  if (chart) {
    try {
      if (chart.getDom?.() === element) {
        return chart;
      }
    } catch (error) {
      console.warn("Failed to inspect chart instance", error);
    }
  }
  chart = disposeChartInstance(chart);
  return echarts.init(element);
}

function disposeInactiveVisuals(activeView = ui.active) {
  if (activeView !== "dashboard") {
    dashboardPipelineChart = disposeChartInstance(dashboardPipelineChart);
    dashboardFeeChart = disposeChartInstance(dashboardFeeChart);
  }
  if (activeView !== "reports") {
    performanceChart = disposeChartInstance(performanceChart);
    warZoneChart = disposeChartInstance(warZoneChart);
  }
  if (activeView !== "digitalCustomer") {
    destroyLive2d();
  }
}

function syncLive2dState() {
  const instance = live2dInstance.value;
  if (!instance) {
    return;
  }
  instance.setText?.(digitalSpeech.draft || digitalSpeech.text || "");
  if (digital.avatarState === "speaking") {
    instance.speak?.();
    instance.setLipSyncLevel?.(speakingMouthLevel());
  } else {
    instance.setLipSyncLevel?.(0);
    instance.stop?.();
  }
}

function normalizeSpeechText(text) {
  return String(text || "").replace(/\s+/g, " ").trim();
}

function estimateSpeechDuration(text) {
  const cjkCount = (text.match(/[\u3400-\u9fff]/g) || []).length;
  const otherCount = Math.max(0, text.length - cjkCount);
  return Math.min(45000, Math.max(1800, cjkCount * 185 + otherCount * 80 + 700));
}

function speakingMouthLevel(elapsedMs = performance.now() - digitalSpeechStartedAt) {
  const elapsed = Math.max(0, elapsedMs) / 1000;
  const wave = (Math.sin(elapsed * Math.PI * 2 * SPEAKING_MOUTH_FREQUENCY) + 1) / 2;
  const roundedWave = Math.pow(wave, 0.6);
  return SPEAKING_MOUTH_MIN + roundedWave * (SPEAKING_MOUTH_MAX - SPEAKING_MOUTH_MIN);
}

function stopDigitalSpeechAnimation() {
  if (digitalSpeechFrame) {
    cancelAnimationFrame(digitalSpeechFrame);
    digitalSpeechFrame = 0;
  }
  if (digitalFallbackTimer) {
    window.clearTimeout(digitalFallbackTimer);
    digitalFallbackTimer = 0;
  }
  digitalSpeech.lipSyncValue = 0;
  live2dInstance.value?.setLipSyncLevel?.(0);
}

function startDigitalSpeechAnimation(text) {
  const speechText = normalizeSpeechText(text);
  stopDigitalSpeechAnimation();
  digitalSpeech.text = speechText;
  digitalSpeech.draft = "";
  digitalSpeech.lipSyncValue = 0;
  digitalSpeechStartedAt = performance.now();
  digitalSpeechDuration = estimateSpeechDuration(speechText);

  const tick = () => {
    if (digital.avatarState !== "speaking") {
      stopDigitalSpeechAnimation();
      return;
    }
    const elapsed = performance.now() - digitalSpeechStartedAt;
    const ratio = digitalSpeechDuration > 0 ? Math.min(1, elapsed / digitalSpeechDuration) : 1;
    const visibleCount = Math.max(1, Math.min(speechText.length, Math.ceil(speechText.length * ratio)));
    digitalSpeech.draft = speechText.slice(0, visibleCount);
    digitalSpeech.lipSyncValue = speakingMouthLevel(elapsed);
    live2dInstance.value?.setText?.(digitalSpeech.draft);
    live2dInstance.value?.setLipSyncLevel?.(digitalSpeech.lipSyncValue);
    digitalSpeechFrame = requestAnimationFrame(tick);
  };

  digitalSpeechFrame = requestAnimationFrame(tick);
}

function markDigitalSpeechBoundary(event) {
  if (!digitalSpeech.text || typeof event.charIndex !== "number") {
    return;
  }
  const count = Math.max(1, Math.min(digitalSpeech.text.length, event.charIndex + (event.charLength || 1)));
  digitalSpeech.draft = digitalSpeech.text.slice(0, count);
  digitalSpeech.lipSyncValue = SPEAKING_MOUTH_MAX;
  live2dInstance.value?.setText?.(digitalSpeech.draft);
  live2dInstance.value?.setLipSyncLevel?.(digitalSpeech.lipSyncValue);
}

function finishDigitalSpeech(utterance) {
  if (utterance && digitalUtterance !== utterance) {
    return;
  }
  digitalUtterance = null;
  digital.speaking = false;
  digital.avatarState = "idle";
  digitalSpeech.draft = digitalSpeech.text;
  stopDigitalSpeechAnimation();
  syncLive2dState();
}

function pickChineseVoice() {
  if (!("speechSynthesis" in window)) {
    return null;
  }
  return window.speechSynthesis.getVoices().find((voice) => {
    const name = `${voice.name || ""} ${voice.lang || ""}`;
    return /zh|cmn|中文|普通话|Chinese/i.test(name);
  }) || null;
}

async function initLive2d() {
  if (!live2dCanvasRef.value || live2d.loading) {
    return;
  }
  if (live2dInstance.value && live2dCanvasEl === live2dCanvasRef.value) {
    syncLive2dState();
    return;
  }
  if (live2dInstance.value) {
    destroyLive2d();
  }
  live2d.loading = true;
  live2d.error = "";
  try {
    const manifestResponse = await fetch("/live2d/manifest.json", { cache: "no-store" });
    if (!manifestResponse.ok) {
      throw new Error("Live2D manifest 未找到");
    }
    const manifest = await manifestResponse.json();
    await loadPlainScript(manifest.adapter || "/live2d/highweb-live2d-adapter.js");
    if (!window.HighwebLive2D?.create) {
      throw new Error("Live2D 适配器不可用");
    }
    live2dInstance.value = await window.HighwebLive2D.create({
      canvas: live2dCanvasRef.value,
      model: manifest.model
    });
    live2dCanvasEl = live2dCanvasRef.value;
    live2d.ready = true;
    syncLive2dState();
  } catch (error) {
    live2d.error = error.message;
    live2d.ready = false;
  } finally {
    live2d.loading = false;
  }
}

function destroyLive2d() {
  stopDigitalSpeechAnimation();
  if ("speechSynthesis" in window) {
    window.speechSynthesis.cancel();
  }
  digitalUtterance = null;
  live2dInstance.value?.destroy?.();
  live2dInstance.value = null;
  live2dCanvasEl = null;
  live2d.ready = false;
  live2d.loading = false;
  live2d.error = "";
}

function speakDigitalAnswer(text) {
  const speechText = normalizeSpeechText(text);
  if (!speechText) {
    return;
  }
  digitalUtterance = null;
  if ("speechSynthesis" in window) {
    window.speechSynthesis.cancel();
  }
  digital.speaking = true;
  digital.avatarState = "speaking";
  startDigitalSpeechAnimation(speechText);
  syncLive2dState();

  if (!("speechSynthesis" in window)) {
    digitalFallbackTimer = window.setTimeout(() => finishDigitalSpeech(), estimateSpeechDuration(speechText));
    return;
  }
  const utterance = new SpeechSynthesisUtterance(speechText);
  utterance.lang = "zh-CN";
  utterance.rate = 1;
  utterance.pitch = 1;
  const voice = pickChineseVoice();
  if (voice) {
    utterance.voice = voice;
  }
  digitalUtterance = utterance;
  utterance.onboundary = markDigitalSpeechBoundary;
  utterance.onend = () => finishDigitalSpeech(utterance);
  utterance.onerror = () => finishDigitalSpeech(utterance);
  window.speechSynthesis.speak(utterance);
}

function askSuggestedDigitalQuestion(question) {
  digital.question = question;
  askDigitalCustomer();
}

async function askDigitalCustomer() {
  const question = digital.question.trim();
  if (!question || digital.loading) {
    return;
  }
  digital.messages.push({ role: "user", content: question });
  digital.question = "";
  digital.error = "";
  digital.loading = true;
  digital.avatarState = "thinking";
  try {
    const result = await api("/api/digital-customer/chat", {
      method: "POST",
      body: JSON.stringify({ question })
    });
    digital.messages.push({ role: "assistant", content: result.answer });
    speakDigitalAnswer(result.voiceText || result.answer);
  } catch (error) {
    digital.avatarState = "idle";
    digital.error = error.message;
  } finally {
    digital.loading = false;
  }
}

async function renderCharts() {
  if (!auth.user) {
    return;
  }
  await nextTick();

  if (ui.active === "dashboard" && dashboardPipelineChartRef.value && dashboardFeeChartRef.value) {
    dashboardPipelineChart = ensureChartInstance(dashboardPipelineChart, dashboardPipelineChartRef.value);
    dashboardFeeChart = ensureChartInstance(dashboardFeeChart, dashboardFeeChartRef.value);
    dashboardPipelineChart.setOption({
      tooltip: { trigger: "item" },
      series: [
        {
          name: "业务转化",
          type: "funnel",
          left: "8%",
          top: 18,
          bottom: 16,
          width: "84%",
          minSize: "28%",
          maxSize: "92%",
          sort: "descending",
          label: { formatter: "{b}：{c}" },
          itemStyle: { borderColor: "#fff", borderWidth: 2 },
          data: dashboardPipeline.value,
          color: ["#176b87", "#2b7a78", "#b7791f", "#64748b", "#16845b"]
        }
      ]
    });
    dashboardFeeChart.setOption({
      tooltip: { formatter: "服务费回收率<br>{c}%" },
      series: [
        {
          type: "gauge",
          min: 0,
          max: 100,
          progress: { show: true, width: 16 },
          axisLine: { lineStyle: { width: 16 } },
          axisTick: { show: false },
          splitLine: { length: 10, lineStyle: { width: 2 } },
          pointer: { width: 5 },
          detail: { formatter: "{value}%", fontSize: 26, color: "#102f4b" },
          data: [{ value: serviceFeeProgress.value.rate, name: "服务费回收" }]
        }
      ]
    });
    dashboardPipelineChart.resize();
    dashboardFeeChart.resize();
    return;
  }

  if (ui.active !== "reports" || !performanceChartRef.value || !warZoneChartRef.value) {
    return;
  }

  performanceChart = ensureChartInstance(performanceChart, performanceChartRef.value);
  warZoneChart = ensureChartInstance(warZoneChart, warZoneChartRef.value);

  const names = state.reports.map(item => item.repName);
  performanceChart.setOption({
    tooltip: { trigger: "axis" },
    legend: { top: 0 },
    grid: { left: 54, right: 24, top: 44, bottom: 36 },
    xAxis: {
      type: "category",
      data: names,
      axisLabel: { interval: 0, rotate: 18 }
    },
    yAxis: { type: "value" },
    series: [
      {
        name: "合同金额",
        type: "bar",
        data: state.reports.map(item => Number(item.contractAmount || 0)),
        itemStyle: { color: "#176b87", borderRadius: [6, 6, 0, 0] }
      },
      {
        name: "放款金额",
        type: "bar",
        data: state.reports.map(item => Number(item.disbursedAmount || 0)),
        itemStyle: { color: "#b7791f", borderRadius: [6, 6, 0, 0] }
      }
    ]
  });
  performanceChart.resize();

  const warZoneData = Object.values(
    state.reports.reduce((acc, item) => {
      const key = item.warZoneName || "未分配";
      acc[key] = acc[key] || { name: key, value: 0 };
      acc[key].value += Number(item.disbursedAmount || 0);
      return acc;
    }, {})
  );

  warZoneChart.setOption({
    tooltip: { trigger: "item" },
    legend: { bottom: 0 },
    series: [
      {
        name: "战区放款金额",
        type: "pie",
        radius: ["44%", "70%"],
        center: ["50%", "44%"],
        data: warZoneData,
        color: ["#176b87", "#b7791f", "#16845b", "#64748b"]
      }
    ]
  });
  warZoneChart.resize();
}

function scheduleVisualRefresh({ reinitLive2d = false } = {}) {
  cancelVisualRefresh();
  visualRefreshFrame = requestAnimationFrame(async () => {
    visualRefreshFrame = 0;
    if (!auth.user) {
      return;
    }
    if (reinitLive2d && ui.active === "digitalCustomer") {
      destroyLive2d();
    }
    disposeInactiveVisuals(ui.active);
    await renderCharts();
    if (ui.active === "digitalCustomer") {
      await nextTick();
      await initLive2d();
    }
  });
}

function handlePageShow() {
  scheduleVisualRefresh({ reinitLive2d: ui.active === "digitalCustomer" });
}

function handleVisibilityRestore() {
  if (document.hidden) {
    return;
  }
  scheduleVisualRefresh({ reinitLive2d: ui.active === "digitalCustomer" });
}

function closeAllModals() {
  Object.keys(modal).forEach(key => {
    modal[key] = false;
  });
  selectedCustomer.value = null;
  selectedContract.value = null;
  selectedFinanceCase.value = null;
  contractMasked.value = false;
}

function closeModal(name) {
  modal[name] = false;
  if (["customerDetail", "negotiation", "intention", "sign", "pool"].includes(name)) {
    selectedCustomer.value = null;
  }
  if (["contractDetail", "submitFinance", "fee"].includes(name)) {
    selectedContract.value = null;
  }
  if (["audit", "disburse"].includes(name)) {
    selectedFinanceCase.value = null;
  }
}

const resizeCharts = () => {
  dashboardPipelineChart?.resize();
  dashboardFeeChart?.resize();
  performanceChart?.resize();
  warZoneChart?.resize();
};

watch(() => ui.active, (nextView, previousView) => {
  if (previousView === "digitalCustomer" && nextView !== "digitalCustomer") {
    destroyLive2d();
  }
  if (previousView === "dashboard" && nextView !== "dashboard") {
    dashboardPipelineChart = disposeChartInstance(dashboardPipelineChart);
    dashboardFeeChart = disposeChartInstance(dashboardFeeChart);
  }
  if (previousView === "reports" && nextView !== "reports") {
    performanceChart = disposeChartInstance(performanceChart);
    warZoneChart = disposeChartInstance(warZoneChart);
  }
  scheduleVisualRefresh();
});

watch(() => [digital.avatarState, digital.speaking, digital.loading], syncLive2dState);

onMounted(async () => {
  await Promise.all([loadAuthOptions(), refreshCaptcha()]);
  if (auth.user) {
    await load(auth.user.id);
  }
  scheduleVisualRefresh({ reinitLive2d: true });
  window.addEventListener("resize", resizeCharts);
  window.addEventListener("pageshow", handlePageShow);
  document.addEventListener("visibilitychange", handleVisibilityRestore);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", resizeCharts);
  window.removeEventListener("pageshow", handlePageShow);
  document.removeEventListener("visibilitychange", handleVisibilityRestore);
  cancelVisualRefresh();
  dashboardPipelineChart = disposeChartInstance(dashboardPipelineChart);
  dashboardFeeChart = disposeChartInstance(dashboardFeeChart);
  performanceChart = disposeChartInstance(performanceChart);
  warZoneChart = disposeChartInstance(warZoneChart);
  destroyLive2d();
});
</script>

<template>
  <section v-if="!auth.user" class="auth-page">
    <div class="auth-visual">
      <img class="auth-logo" src="/logo.png" alt="大富翁金融服务">
      <span class="eyebrow">DAFUWENG CRM</span>
      <h1>贷款业务一体化工作台</h1>
      <p>客户开发、合同签约、金融审核、服务费收取、业绩统计和公海规则统一管理。</p>
      <div class="auth-kpis">
        <div><strong>8</strong><span>销售部门</span></div>
        <div><strong>2</strong><span>战区管理</span></div>
        <div><strong>7+</strong><span>业务角色</span></div>
      </div>
    </div>

    <div class="auth-card">
      <div class="auth-tabs">
        <button :class="{ active: auth.mode === 'login' }" @click="auth.mode = 'login'; auth.error = ''">登录</button>
        <button :class="{ active: auth.mode === 'register' }" @click="auth.mode = 'register'; auth.error = ''">注册</button>
      </div>

      <form v-if="auth.mode === 'login'" class="auth-form" @submit.prevent="login">
        <h2>账号登录</h2>
        <p class="hint">默认超级管理员：admin / 123456</p>
        <input v-model="loginForm.loginName" placeholder="登录账号" required>
        <input v-model="loginForm.password" type="password" placeholder="密码" required>
        <div class="captcha-row">
          <input v-model="loginForm.captchaCode" placeholder="验证码" required>
          <button class="captcha" type="button" v-html="auth.captchaImage" @click="refreshCaptcha"></button>
        </div>
        <p v-if="auth.error" class="error">{{ auth.error }}</p>
        <p v-if="auth.message" class="success">{{ auth.message }}</p>
        <button class="primary wide">进入系统</button>
      </form>

      <form v-else class="auth-form" @submit.prevent="register">
        <h2>注册账号</h2>
        <input v-model="registerForm.name" placeholder="姓名" required>
        <input v-model="registerForm.loginName" placeholder="登录账号" required>
        <input v-model="registerForm.password" type="password" placeholder="密码" required>
        <select v-model="registerForm.role">
          <option v-for="role in auth.options.roles" :key="role.value" :value="role.value">{{ role.label }}</option>
        </select>
        <select v-if="['SALES_REP', 'DEPARTMENT_MANAGER'].includes(registerForm.role)" v-model="registerForm.departmentId" @change="departmentChanged">
          <option v-for="department in auth.options.departments" :key="department.id" :value="department.id">{{ department.name }}</option>
        </select>
        <select v-if="registerForm.role === 'WAR_DIRECTOR'" v-model="registerForm.warZoneId">
          <option v-for="zone in auth.options.warZones" :key="zone.id" :value="zone.id">{{ zone.name }}</option>
        </select>
        <div class="captcha-row">
          <input v-model="registerForm.captchaCode" placeholder="验证码" required>
          <button class="captcha" type="button" v-html="auth.captchaImage" @click="refreshCaptcha"></button>
        </div>
        <p v-if="auth.error" class="error">{{ auth.error }}</p>
        <button class="primary wide">创建账号</button>
      </form>
    </div>
  </section>

  <template v-else>
    <header class="topbar">
      <div class="brand">
        <img class="brand-logo" src="/logo.png" alt="大富翁金融服务">
        <div>
          <strong>大富翁金融服务</strong>
          <span>贷款业务管理系统</span>
        </div>
      </div>
      <div class="top-actions">
        <label v-if="canSwitchActor" class="identity">
          数据视角
          <select v-model="state.actorId" @change="load(state.actorId)">
            <option v-for="item in actorOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </label>
        <div class="user-chip">{{ auth.user.name }} · {{ auth.user.roleName }}</div>
        <button @click="logout">退出</button>
      </div>
    </header>

    <div class="layout">
      <aside class="sidebar">
        <button v-for="item in navItems" :key="item.key" :class="{ active: ui.active === item.key }" @click="ui.active = item.key">
          {{ item.label }}
        </button>
      </aside>

      <main>
        <p v-if="isSuperAdmin" class="notice banner">当前账号为超级管理员，具备全系统功能权限，并可切换不同数据视角进行演示或排查。</p>

        <section v-if="ui.active === 'dashboard'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Business Overview</span>
              <h1>业务总览</h1>
            </div>
            <button v-if="canExecutePoolRule" class="primary" @click="autoPool">执行公海规则</button>
          </div>

          <div class="dashboard-hero">
            <div>
              <span class="eyebrow">Today Focus</span>
              <h2>经营驾驶舱</h2>
              <p>客户、合同、金融进件与服务费回收集中展示，便于管理层快速判断当前业务推进情况。</p>
            </div>
            <div class="hero-number">
              <span>服务费待回收</span>
              <strong>{{ yuan(serviceFeeProgress.outstanding) }}</strong>
            </div>
          </div>

          <div class="stats executive-stats">
            <div class="stat"><span>客户总数</span><strong>{{ state.dashboard.customerCount || 0 }}</strong></div>
            <div class="stat"><span>意向客户</span><strong>{{ state.dashboard.intentionCount || 0 }}</strong></div>
            <div class="stat"><span>合同金额</span><strong>{{ yuan(state.dashboard.contractAmount) }}</strong></div>
            <div class="stat"><span>放款金额</span><strong>{{ yuan(state.dashboard.disbursedAmount) }}</strong></div>
            <div class="stat"><span>已收服务费</span><strong>{{ yuan(state.dashboard.serviceFeeReceived) }}</strong></div>
            <div class="stat"><span>公海客户</span><strong>{{ state.dashboard.publicPoolCount || 0 }}</strong></div>
          </div>

          <div class="dashboard-grid">
            <div class="chart-card">
              <h2>业务转化漏斗</h2>
              <div ref="dashboardPipelineChartRef" class="chart"></div>
            </div>
            <div class="chart-card">
              <h2>服务费回收率</h2>
              <div ref="dashboardFeeChartRef" class="chart"></div>
              <p class="chart-note">已收 {{ yuan(serviceFeeProgress.received) }} / 应收 {{ yuan(serviceFeeProgress.expected) }}</p>
            </div>
          </div>

          <div class="three-col">
            <div class="panel">
              <h2>近期客户</h2>
              <div v-for="customer in visibleCustomers.slice(0, 6)" :key="customer.id" class="mini-row">
                <div>
                  <strong>{{ customer.name }}</strong>
                  <span>{{ customer.phone }} · {{ customer.ownerName }}</span>
                </div>
                <span class="tag" :class="statusClass(customer.status)">{{ customer.status }}</span>
              </div>
            </div>

            <div class="panel">
              <h2>金融进件</h2>
              <div v-for="item in state.financeCases.slice(0, 6)" :key="item.id" class="mini-row">
                <div>
                  <strong>{{ item.id }}</strong>
                  <span>{{ byId(state.contracts, item.contractId).contractNo }}</span>
                </div>
                <span class="tag" :class="statusClass(item.status)">{{ item.status }}</span>
              </div>
            </div>

            <div class="panel">
              <h2>待办提醒</h2>
              <div v-for="item in dashboardTodos" :key="item.label" class="mini-row">
                <div>
                  <strong>{{ item.label }}</strong>
                  <span>需要持续跟进</span>
                </div>
                <span class="tag warn">{{ item.value }}</span>
              </div>
              <h2 class="panel-subtitle">最新合同</h2>
              <div v-for="contract in recentContracts" :key="contract.id" class="mini-row">
                <div>
                  <strong>{{ contract.contractNo }}</strong>
                  <span>{{ contract.customerName }} · {{ yuan(contract.amount) }}</span>
                </div>
                <span class="tag" :class="statusClass(contract.status)">{{ contract.status }}</span>
              </div>
            </div>
          </div>
        </section>

        <section v-if="ui.active === 'customers'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Customer</span>
              <h1>客户管理</h1>
            </div>
            <div v-if="canCheckCustomer" class="inline">
              <input v-model="ui.checkKeyword" placeholder="手机号 / 身份证号">
              <button @click="checkCustomer">查重</button>
            </div>
          </div>

          <p v-if="ui.checkResult" class="notice">{{ ui.checkResult }}</p>

          <form v-if="canCreateCustomer" class="form-grid" @submit.prevent="createCustomer">
            <select v-model="customerForm.type">
              <option value="个人">个人</option>
              <option value="企业">企业</option>
            </select>
            <input v-model="customerForm.name" required placeholder="客户姓名">
            <input v-model="customerForm.phone" required placeholder="联系电话">
            <input v-model="customerForm.idNo" placeholder="身份证号">
            <input v-model="customerForm.companyName" placeholder="企业名称">
            <input v-model="customerForm.licenseNo" placeholder="营业执照号">
            <select v-model="customerForm.source">
              <option v-for="source in sourceOptions" :key="source" :value="source">{{ source }}</option>
            </select>
            <select v-model="customerForm.ownerId">
              <option v-for="rep in salesReps" :key="rep.id" :value="rep.id">{{ rep.name }}</option>
            </select>
            <input v-model="customerForm.loanIntentAmount" type="number" min="0" placeholder="意向金额">
            <input v-model="customerForm.loanPurpose" placeholder="贷款用途">
            <button class="primary full">新增客户</button>
          </form>

          <p v-else class="notice">当前角色不执行客户录入。你仍然可以查看客户详情、洽谈记录、贷款意向和公海规则结果。</p>

          <div class="table-wrap">
            <div class="table-title">客户列表</div>
            <table>
              <thead>
                <tr>
                  <th>客户</th>
                  <th>归属</th>
                  <th>状态</th>
                  <th>来源</th>
                  <th>最近跟进</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="customer in visibleCustomers" :key="customer.id">
                  <td>
                    <strong>{{ customer.name }}</strong><br>
                    <small>{{ customer.phone }} {{ customer.companyName }}</small>
                  </td>
                  <td>
                    {{ customer.ownerName }}<br>
                    <small>{{ customer.departmentName }}</small>
                  </td>
                  <td><span class="tag" :class="statusClass(customer.status)">{{ customer.status }}</span></td>
                  <td>{{ customer.source }}</td>
                  <td>{{ shortDate(customer.lastContactAt) }}</td>
                  <td class="actions">
                    <button @click="openCustomerDetail(customer)">详情</button>
                    <button v-if="canTrackCustomer" @click="openNegotiationModal(customer)">洽谈记录</button>
                    <button v-if="canTrackCustomer" @click="openIntentionModal(customer)">意向</button>
                    <button v-if="canTrackCustomer && !['已签约', '已提交金融', '金融审核', '已放款'].includes(customer.status)" @click="openSignModal(customer)">签约</button>
                    <button v-if="canMoveToPool && customer.status !== '公海'" @click="openPoolModal(customer)">投入公海</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="panel pool-panel">
            <div class="section-head compact">
              <div>
                <span class="eyebrow">Public Pool</span>
                <h2>公海客户库</h2>
              </div>
            </div>
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>客户</th>
                    <th>原因</th>
                    <th>更新时间</th>
                    <th>操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="customer in state.publicPool" :key="customer.id">
                    <td>
                      <strong>{{ customer.name }}</strong><br>
                      <small>{{ customer.phone }} {{ customer.companyName }}</small>
                    </td>
                    <td>{{ customer.poolReason || "公海客户" }}</td>
                    <td>{{ shortDate(customer.updatedAt) }}</td>
                    <td class="actions">
                      <button @click="openCustomerDetail(customer)">详情</button>
                      <button v-if="canClaimPool" class="primary" @click="claimPoolCustomer(customer)">领取</button>
                    </td>
                  </tr>
                  <tr v-if="!state.publicPool.length">
                    <td colspan="4"><span class="subtle">当前没有公海客户。</span></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </section>

        <section v-if="ui.active === 'contracts'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Contract</span>
              <h1>合同管理</h1>
            </div>
          </div>

          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>合同</th>
                  <th>客户</th>
                  <th>销售</th>
                  <th>合同金额</th>
                  <th>服务费</th>
                  <th>附件</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="contract in state.contracts" :key="contract.id">
                  <td>
                    <strong>{{ contract.contractNo }}</strong><br>
                    <small>{{ shortDate(contract.signedAt) }}</small>
                  </td>
                  <td>
                    {{ contract.customerName }}<br>
                    <small>{{ contract.customerPhone }}</small>
                  </td>
                  <td>
                    {{ contract.ownerName }}<br>
                    <small>{{ contract.departmentName }}</small>
                  </td>
                  <td>{{ yuan(contract.amount) }}</td>
                  <td>{{ yuan(contract.serviceFeeReceived) }} / {{ yuan(contract.serviceFeeExpected) }}</td>
                  <td>
                    <span v-if="(contract.attachments || []).length" class="tag">{{ (contract.attachments || []).length }} 个附件</span>
                    <span v-else class="subtle">无附件</span>
                  </td>
                  <td><span class="tag" :class="statusClass(contract.status)">{{ contract.status }}</span></td>
                  <td class="actions">
                    <button @click="openContractDetail(contract)">详情</button>
                    <button @click="exportContract(contract, false, 'pdf')">下载PDF</button>
                    <button @click="openContractDetail(contract, true)">脱敏预览</button>
                    <button v-if="canSendFinance(contract)" @click="openSubmitFinanceModal(contract)">送金融</button>
                    <button v-if="canCollectFee" @click="openFeeModal(contract)">收款</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-if="ui.active === 'finance'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Finance</span>
              <h1>金融审核</h1>
            </div>
          </div>

          <div class="finance-cards">
            <div class="stat"><span>待处理进件</span><strong>{{ financePendingCount }}</strong></div>
            <div class="stat"><span>已放款进件</span><strong>{{ financeDisbursedCount }}</strong></div>
            <div class="stat"><span>实际放款金额</span><strong>{{ yuan(state.dashboard.disbursedAmount) }}</strong></div>
          </div>

          <p class="notice">当前版本已模拟银行审批回执流程：金融专员可在“审核”弹窗中选择“银行审批回执”步骤录入银行审批意见，审批通过后进件状态转为“待放款”，再执行“放款”。</p>

          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>进件</th>
                  <th>合同 / 客户</th>
                  <th>产品</th>
                  <th>银行</th>
                  <th>审核意见</th>
                  <th>状态</th>
                  <th>放款金额</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in state.financeCases" :key="item.id">
                  <td>
                    <strong>{{ item.id }}</strong><br>
                    <small>{{ shortDate(item.createdAt) }}</small>
                  </td>
                  <td>
                    {{ byId(state.contracts, item.contractId).contractNo }}<br>
                    <small>{{ byId(state.contracts, item.contractId).customerName }}</small>
                  </td>
                  <td>{{ byId(state.products, item.productId).name || "待定" }}</td>
                  <td>{{ byId(state.banks, item.bankId).name || "待定" }}</td>
                  <td>{{ latestReview(item) }}</td>
                  <td><span class="tag" :class="statusClass(item.status)">{{ item.status }}</span></td>
                  <td>{{ item.disbursement ? yuan(item.disbursement.approvedAmount) : "-" }}</td>
                  <td class="actions">
                    <button v-if="canAuditFinance" @click="openAuditModal(item)">审核</button>
                    <button v-if="canAuditFinance" :disabled="!canDisburseItem(item)" @click="openDisburseModal(item)">放款</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-if="ui.active === 'reports'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Performance</span>
              <h1>业绩统计</h1>
            </div>
          </div>

          <div class="chart-grid">
            <div class="chart-card">
              <h2>销售合同 / 放款对比</h2>
              <div ref="performanceChartRef" class="chart"></div>
            </div>
            <div class="chart-card">
              <h2>战区放款占比</h2>
              <div ref="warZoneChartRef" class="chart"></div>
            </div>
          </div>

          <div class="table-wrap report-table">
            <div class="report-title">销售业绩排行表</div>
            <table>
              <thead>
                <tr>
                  <th>排名</th>
                  <th>销售</th>
                  <th>部门</th>
                  <th>战区</th>
                  <th>客户</th>
                  <th>合同金额</th>
                  <th>放款金额</th>
                  <th>服务费</th>
                  <th>提成</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(item, index) in state.reports" :key="item.repId">
                  <td>{{ index + 1 }}</td>
                  <td>{{ item.repName }}</td>
                  <td>{{ item.departmentName }}</td>
                  <td>{{ item.warZoneName }}</td>
                  <td>{{ item.customerCount }}</td>
                  <td>{{ yuan(item.contractAmount) }}</td>
                  <td>{{ yuan(item.disbursedAmount) }}</td>
                  <td>{{ yuan(item.serviceFeeReceived) }}</td>
                  <td>{{ yuan(item.commission) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-if="ui.active === 'digitalCustomer'">
          <div class="section-head">
            <div>
              <span class="eyebrow">Digital Customer</span>
              <h1>数字客户</h1>
            </div>
          </div>

          <div class="digital-layout">
            <div class="digital-stage">
              <div class="live2d-shell" :class="[digital.avatarState, { speaking: digital.avatarState === 'speaking', ready: live2d.ready }]">
                <canvas ref="live2dCanvasRef" class="live2d-canvas" aria-label="数字客户 Live2D 形象"></canvas>
                <div v-if="!live2d.ready" class="digital-avatar" :class="[digital.avatarState, { speaking: digital.avatarState === 'speaking' }]">
                  <div class="avatar-face">
                    <span class="eye"></span>
                    <span class="eye"></span>
                    <span class="mouth"></span>
                  </div>
                </div>
              </div>
              <div class="digital-status">
                <strong>{{ digital.avatarState === "thinking" ? "思考中" : digital.avatarState === "speaking" ? "语音播报中" : "在线" }}</strong>
                <span>后端调用千问模型，前端负责语音播报和口型展示。</span>
              </div>
            </div>

            <div class="digital-chat panel">
              <div class="quick-questions">
                <button v-for="question in suggestedDigitalQuestions" :key="question" @click="askSuggestedDigitalQuestion(question)">
                  {{ question }}
                </button>
              </div>
              <div class="chat-window">
                <div v-for="(message, index) in digital.messages" :key="index" class="chat-bubble" :class="message.role">
                  {{ message.content }}
                </div>
                <div v-if="digital.loading" class="chat-bubble assistant">正在组织回答...</div>
              </div>
              <p v-if="digital.error" class="error">{{ digital.error }}</p>
              <form class="chat-input" @submit.prevent="askDigitalCustomer">
                <textarea v-model="digital.question" rows="3" placeholder="请输入你的问题，例如：合同附件在哪里上传？"></textarea>
                <button class="primary" :disabled="digital.loading">{{ digital.loading ? "发送中" : "发送" }}</button>
              </form>
            </div>
          </div>
        </section>
      </main>
    </div>

    <div v-if="modal.customerDetail && selectedCustomer" class="modal-mask" @click.self="closeModal('customerDetail')">
      <section class="modal-card">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Customer Detail</span>
            <h2>{{ selectedCustomer.name }}</h2>
          </div>
          <button @click="closeModal('customerDetail')">关闭</button>
        </div>

        <div class="detail-grid">
          <div><span>客户类型</span><strong>{{ selectedCustomer.type }}</strong></div>
          <div><span>联系电话</span><strong>{{ selectedCustomer.phone }}</strong></div>
          <div><span>身份证号</span><strong>{{ selectedCustomer.idNo || "未填写" }}</strong></div>
          <div><span>企业名称</span><strong>{{ selectedCustomer.companyName || "无" }}</strong></div>
          <div><span>营业执照号</span><strong>{{ selectedCustomer.licenseNo || "未填写" }}</strong></div>
          <div><span>归属销售</span><strong>{{ selectedCustomer.ownerName || "公海客户" }}</strong></div>
          <div><span>所属部门</span><strong>{{ selectedCustomer.departmentName || "未分配" }}</strong></div>
          <div><span>当前状态</span><strong>{{ selectedCustomer.status }}</strong></div>
        </div>

        <h3>洽谈记录</h3>
        <div v-if="customerNegotiations.length" class="timeline">
          <div v-for="item in customerNegotiations" :key="item.id">
            <strong>{{ item.method }} · {{ item.result }}</strong>
            <p>{{ item.summary }}</p>
            <small>{{ shortDateTime(item.at) }}</small>
          </div>
        </div>
        <p v-else class="empty">暂无洽谈记录</p>

        <h3>贷款意向</h3>
        <div v-if="customerIntentions.length" class="timeline">
          <div v-for="item in customerIntentions" :key="item.id">
            <strong>{{ yuan(item.amount) }} · {{ item.status }}</strong>
            <p>{{ item.purpose || "未填写用途" }}，成交概率 {{ item.probability }}%</p>
            <small>{{ item.expectedDate || "未设置预计日期" }}</small>
          </div>
        </div>
        <p v-else class="empty">暂无贷款意向</p>

        <div class="section-inline">
          <h3>客户批注</h3>
          <button v-if="canAddCustomerNote" @click="openNoteModal()">新增批注</button>
        </div>
        <div v-if="customerComments.length" class="timeline">
          <div v-for="(item, index) in customerComments" :key="index">
            <strong>{{ item.byUserId }}</strong>
            <p>{{ item.content }}</p>
            <small>{{ shortDateTime(item.at) }}</small>
          </div>
        </div>
        <p v-else class="empty">暂无客户批注</p>
      </section>
    </div>

    <div v-if="modal.note && selectedCustomer" class="modal-mask" @click.self="closeModal('note')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Customer Note</span>
            <h2>新增客户批注</h2>
          </div>
          <button @click="closeModal('note')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitCustomerNote">
          <textarea v-model="noteForm.content" rows="5" placeholder="请输入客户批注内容" required></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('note')">取消</button>
            <button class="primary">保存批注</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.negotiation && selectedCustomer" class="modal-mask" @click.self="closeModal('negotiation')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Negotiation</span>
            <h2>新增洽谈记录</h2>
          </div>
          <button @click="closeModal('negotiation')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitNegotiation">
          <div class="modal-grid two">
            <select v-model="negotiationForm.method">
              <option v-for="item in negotiationMethods" :key="item" :value="item">{{ item }}</option>
            </select>
            <select v-model="negotiationForm.result">
              <option v-for="item in negotiationResults" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <input v-model="negotiationForm.nextAt" type="datetime-local" placeholder="下次跟进时间">
          <textarea v-model="negotiationForm.summary" rows="5" placeholder="洽谈记录内容" required></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('negotiation')">取消</button>
            <button class="primary">保存洽谈记录</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.intention && selectedCustomer" class="modal-mask" @click.self="closeModal('intention')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Intention</span>
            <h2>新增贷款意向</h2>
          </div>
          <button @click="closeModal('intention')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitIntention">
          <div class="modal-grid two">
            <input v-model="intentionForm.amount" type="number" min="0" placeholder="意向金额" required>
            <input v-model="intentionForm.expectedDate" type="date" placeholder="预计签约日期">
          </div>
          <div class="modal-grid two">
            <input v-model="intentionForm.probability" type="number" min="0" max="100" placeholder="成交概率">
            <select v-model="intentionForm.status">
              <option v-for="item in intentionStatuses" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <textarea v-model="intentionForm.purpose" rows="4" placeholder="贷款用途"></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('intention')">取消</button>
            <button class="primary">保存贷款意向</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.sign && selectedCustomer" class="modal-mask" @click.self="closeModal('sign')">
      <section class="modal-card">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Sign Contract</span>
            <h2>客户签约</h2>
          </div>
          <button @click="closeModal('sign')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitSignContract">
          <div class="modal-grid two">
            <input v-model="signForm.contractNo" placeholder="合同编号，留空则系统生成">
            <input v-model="signForm.amount" type="number" min="0" placeholder="合同金额" required>
          </div>
          <label class="file-picker">
            <span>合同文件</span>
            <input ref="signAttachmentInputRef" type="file" multiple @change="setSignFiles">
          </label>
          <p class="hint">
            可上传纸质合同扫描件、照片或电子合同文件；未选择文件时，系统不会生成任何合同附件下载项。
            <template v-if="signForm.files.length">已选择 {{ signForm.files.length }} 个文件。</template>
          </p>
          <div class="modal-actions">
            <button type="button" @click="closeModal('sign')">取消</button>
            <button class="primary">确认签约</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.pool && selectedCustomer" class="modal-mask" @click.self="closeModal('pool')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Public Pool</span>
            <h2>投入公海</h2>
          </div>
          <button @click="closeModal('pool')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitMoveToPool">
          <textarea v-model="poolForm.reason" rows="4" placeholder="请输入投入公海原因" required></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('pool')">取消</button>
            <button class="primary">确认投入公海</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.contractDetail && selectedContract" class="modal-mask" @click.self="closeModal('contractDetail')">
      <section class="modal-card contract-modal">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Contract</span>
            <h2>{{ selectedContract.contractNo }}</h2>
          </div>
          <div class="actions">
            <button @click="closeModal('contractDetail')">关闭</button>
          </div>
        </div>

        <div class="contract-tools">
          <button :class="{ active: !contractMasked }" @click="contractMasked = false">原始合同</button>
          <button :class="{ active: contractMasked }" @click="contractMasked = true">脱敏合同</button>
          <button @click="exportContract(selectedContract, contractMasked, 'png')">下载 PNG</button>
          <button @click="exportContract(selectedContract, contractMasked, 'jpg')">下载 JPG</button>
          <button @click="exportContract(selectedContract, contractMasked, 'pdf')">下载 PDF</button>
          <span>脱敏会对手机号、身份证号、营业执照号使用高斯模糊。</span>
        </div>

        <div class="attachment-list">
          <strong>合同附件</strong>
          <button v-for="attachment in selectedContract.attachments || []" :key="attachment.name" @click="downloadAttachment(selectedContract, attachment)">
            {{ attachment.name }}<template v-if="attachment.size"> · {{ fileSize(attachment.size) }}</template> · 下载
          </button>
          <span v-if="!(selectedContract.attachments || []).length">暂无合同附件</span>
        </div>

        <form class="attachment-upload" @submit.prevent="submitContractUpload">
          <label class="file-picker">
            <span>上传合同文件</span>
            <input ref="contractAttachmentInputRef" type="file" multiple @change="setContractUploadFiles">
          </label>
          <button class="primary" :disabled="contractUpload.uploading">
            {{ contractUpload.uploading ? "上传中" : "上传" }}
          </button>
          <p v-if="contractUpload.message" class="hint">{{ contractUpload.message }}</p>
        </form>

        <div class="contract-preview-shell">
          <div class="contract-render" v-html="contractPaperMarkup(selectedContract, contractMasked)"></div>
        </div>
      </section>
    </div>

    <div v-if="modal.submitFinance && selectedContract" class="modal-mask" @click.self="closeModal('submitFinance')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Submit Finance</span>
            <h2>送金融审核</h2>
          </div>
          <button @click="closeModal('submitFinance')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitFinanceCase">
          <div class="modal-grid two">
            <select v-model="submitFinanceForm.specialistId">
              <option v-for="user in financeSpecialists" :key="user.id" :value="user.id">{{ user.name }}</option>
            </select>
            <select v-model="submitFinanceForm.productId">
              <option v-for="product in state.products" :key="product.id" :value="product.id">{{ product.name }}</option>
            </select>
          </div>
          <select v-model="submitFinanceForm.bankId">
            <option v-for="bank in state.banks" :key="bank.id" :value="bank.id">{{ bank.name }}</option>
          </select>
          <div class="modal-actions">
            <button type="button" @click="closeModal('submitFinance')">取消</button>
            <button class="primary">确认送金融</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.fee && selectedContract" class="modal-mask" @click.self="closeModal('fee')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Service Fee</span>
            <h2>服务费收款</h2>
          </div>
          <button @click="closeModal('fee')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitFee">
          <div class="modal-grid two">
            <input v-model="feeForm.amount" type="number" min="0" placeholder="收款金额" required>
            <select v-model="feeForm.phase">
              <option v-for="item in feePhases" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <select v-model="feeForm.method">
            <option v-for="item in feeMethods" :key="item" :value="item">{{ item }}</option>
          </select>
          <textarea v-model="feeForm.remark" rows="4" placeholder="收款备注"></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('fee')">取消</button>
            <button class="primary">确认收款</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.audit && selectedFinanceCase" class="modal-mask" @click.self="closeModal('audit')">
      <section class="modal-card">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Finance Audit</span>
            <h2>金融审核 / 银行审批回执</h2>
          </div>
          <button @click="closeModal('audit')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitAudit">
          <div class="modal-grid two">
            <select v-model="auditForm.step">
              <option v-for="item in financeSteps" :key="item" :value="item">{{ item }}</option>
            </select>
            <select v-model="auditForm.result">
              <option v-for="item in financeResults" :key="item" :value="item">{{ item }}</option>
            </select>
          </div>
          <div class="modal-grid two">
            <select v-model="auditForm.specialistId">
              <option v-for="user in financeSpecialists" :key="user.id" :value="user.id">{{ user.name }}</option>
            </select>
            <select v-model="auditForm.productId">
              <option v-for="product in state.products" :key="product.id" :value="product.id">{{ product.name }}</option>
            </select>
          </div>
          <div class="modal-grid two">
            <select v-model="auditForm.bankId">
              <option v-for="bank in state.banks" :key="bank.id" :value="bank.id">{{ bank.name }}</option>
            </select>
            <input v-model="auditForm.nextStatus" disabled placeholder="下一状态">
          </div>
          <textarea v-model="auditForm.comment" rows="5" placeholder="审核意见 / 银行回执内容" required></textarea>
          <div class="modal-actions">
            <button type="button" @click="closeModal('audit')">取消</button>
            <button class="primary">保存审核记录</button>
          </div>
        </form>
      </section>
    </div>

    <div v-if="modal.disburse && selectedFinanceCase" class="modal-mask" @click.self="closeModal('disburse')">
      <section class="modal-card modal-compact">
        <div class="modal-head">
          <div>
            <span class="eyebrow">Disbursement</span>
            <h2>确认放款</h2>
          </div>
          <button @click="closeModal('disburse')">关闭</button>
        </div>
        <form class="modal-form" @submit.prevent="submitDisbursement">
          <input v-model="disburseForm.approvedAmount" type="number" min="0" placeholder="实际放款金额" required>
          <input v-model="disburseForm.bankRef" placeholder="银行流水号 / 批复号">
          <div class="modal-actions">
            <button type="button" @click="closeModal('disburse')">取消</button>
            <button class="primary">确认放款</button>
          </div>
        </form>
      </section>
    </div>
  </template>
</template>
