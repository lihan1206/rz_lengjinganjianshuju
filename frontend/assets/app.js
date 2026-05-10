const apiBase = `${window.location.protocol}//${window.location.hostname}:8080/api`;

const state = {
    token: localStorage.getItem('prismguard_token') || '',
    user: readStoredUser(),
    recordsPage: 0,
    recordsSize: 10,
    auditPage: 0,
    auditSize: 10,
    deleteId: null,
    charts: {},
    operators: [],
};

const dom = {};

document.addEventListener('DOMContentLoaded', async () => {
    cacheDom();
    bindEvents();
    await boot();
});

function cacheDom() {
    dom.loginPage = document.getElementById('loginPage');
    dom.appShell = document.getElementById('appShell');
    dom.loginForm = document.getElementById('loginForm');
    dom.loginBtn = document.getElementById('loginBtn');
    dom.username = document.getElementById('username');
    dom.password = document.getElementById('password');
    dom.logoutBtn = document.getElementById('logoutBtn');
    dom.refreshBtn = document.getElementById('refreshBtn');
    dom.exportBtn = document.getElementById('exportBtn');
    dom.addRecordBtn = document.getElementById('addRecordBtn');
    dom.currentUserCard = document.getElementById('currentUserCard');
    dom.recordsTbody = document.getElementById('recordsTbody');
    dom.recordsMeta = document.getElementById('recordsMeta');
    dom.pagination = document.getElementById('pagination');
    dom.auditTbody = document.getElementById('auditTbody');
    dom.auditMeta = document.getElementById('auditMeta');
    dom.auditPagination = document.getElementById('auditPagination');
    dom.configList = document.getElementById('configList');
    dom.filterPerson = document.getElementById('filterPerson');
    dom.filterLocation = document.getElementById('filterLocation');
    dom.filterItemType = document.getElementById('filterItemType');
    dom.filterResult = document.getElementById('filterResult');
    dom.filterOperator = document.getElementById('filterOperator');
    dom.searchBtn = document.getElementById('searchBtn');
    dom.recordModal = new bootstrap.Modal(document.getElementById('recordModal'));
    dom.deleteModal = new bootstrap.Modal(document.getElementById('deleteModal'));
    dom.recordModalTitle = document.getElementById('recordModalTitle');
    dom.recordForm = document.getElementById('recordForm');
    dom.recordId = document.getElementById('recordId');
    dom.personName = document.getElementById('personName');
    dom.idNumber = document.getElementById('idNumber');
    dom.itemType = document.getElementById('itemType');
    dom.checkTime = document.getElementById('checkTime');
    dom.location = document.getElementById('location');
    dom.result = document.getElementById('result');
    dom.operatorId = document.getElementById('operatorId');
    dom.remarks = document.getElementById('remarks');
    dom.saveRecordBtn = document.getElementById('saveRecordBtn');
    dom.confirmDeleteBtn = document.getElementById('confirmDeleteBtn');
    dom.deleteText = document.getElementById('deleteText');
    dom.toast = new bootstrap.Toast(document.getElementById('toast'));
    dom.toastBody = document.getElementById('toastBody');
    dom.trendChart = document.getElementById('trendChart');
    dom.resultChart = document.getElementById('resultChart');
    dom.locationChart = document.getElementById('locationChart');
    dom.operatorChart = document.getElementById('operatorChart');
    dom.statTotal = document.getElementById('statTotal');
    dom.statPass = document.getElementById('statPass');
    dom.statFail = document.getElementById('statFail');
    dom.statWarning = document.getElementById('statWarning');
    dom.passRateBadge = document.getElementById('passRateBadge');
    dom.auditNavBtn = document.getElementById('auditNavBtn');
    dom.configNavBtn = document.getElementById('configNavBtn');
}

function bindEvents() {
    dom.loginForm.addEventListener('submit', handleLogin);
    dom.logoutBtn.addEventListener('click', handleLogout);
    dom.refreshBtn.addEventListener('click', refreshAll);
    dom.exportBtn.addEventListener('click', exportCurrentRecords);
    dom.addRecordBtn.addEventListener('click', openCreateModal);
    dom.searchBtn.addEventListener('click', () => {
        state.recordsPage = 0;
        loadRecords();
    });
    dom.saveRecordBtn.addEventListener('click', saveRecord);
    dom.confirmDeleteBtn.addEventListener('click', confirmDelete);
    document.querySelectorAll('[data-tab]').forEach((btn) => {
        btn.addEventListener('click', () => switchTab(btn.dataset.tab, btn));
    });
}

async function boot() {
    if (!state.token) {
        showLogin();
        return;
    }
    try {
        await loadCurrentUser();
        showApp();
        const results = await Promise.allSettled([
            loadOperators(),
            loadDashboard(),
            loadRecords(),
            loadAuditLogsIfAllowed(),
            loadConfigsIfAllowed(),
        ]);
        const failed = results.find((item) => item.status === 'rejected');
        if (failed) {
            throw failed.reason;
        }
    } catch (error) {
        logoutSilently();
        showToast(error.message || '登录状态已失效，请重新登录');
        showLogin();
    }
}

function showLogin() {
    dom.loginPage.classList.remove('d-none');
    dom.appShell.classList.add('d-none');
}

function showApp() {
    dom.loginPage.classList.add('d-none');
    dom.appShell.classList.remove('d-none');
    dom.currentUserCard.innerHTML = `
        <div class="fw-semibold text-white">${escapeHtml(state.user.username)}</div>
        <div class="mt-1">${roleLabel(state.user.role)}</div>
    `;
    const isAdmin = state.user.role === 'ADMIN';
    const isAuditor = state.user.role === 'AUDITOR' || isAdmin;
    dom.configNavBtn.classList.toggle('d-none', !isAdmin);
    dom.auditNavBtn.classList.toggle('d-none', !isAuditor);
    dom.addRecordBtn.classList.toggle('d-none', state.user.role === 'AUDITOR');
}

async function handleLogin(event) {
    event.preventDefault();
    const username = dom.username.value.trim();
    const password = dom.password.value;
    if (!username || !password) {
        showToast('请输入用户名和密码');
        return;
    }
    setLoading(dom.loginBtn, true);
    try {
        const response = await fetchJson('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password }),
            auth: false,
        });
        state.token = response.token;
        state.user = response.user;
        localStorage.setItem('prismguard_token', state.token);
        localStorage.setItem('prismguard_user', JSON.stringify(state.user));
        showApp();
        await Promise.allSettled([
            loadOperators(),
            loadDashboard(),
            loadRecords(),
            loadAuditLogsIfAllowed(),
            loadConfigsIfAllowed(),
        ]);
        showToast('登录成功');
    } catch (error) {
        showToast(error.message || '登录失败');
    } finally {
        setLoading(dom.loginBtn, false);
    }
}

function handleLogout() {
    logoutSilently();
    showLogin();
    showToast('已退出登录');
}

function logoutSilently() {
    state.token = '';
    state.user = null;
    localStorage.removeItem('prismguard_token');
    localStorage.removeItem('prismguard_user');
}

async function loadCurrentUser() {
    const response = await fetchJson('/auth/me');
    state.user = response;
    localStorage.setItem('prismguard_user', JSON.stringify(response));
}

async function loadOperators() {
    const response = await fetchJson('/users/operators');
    state.operators = response || [];
    const options = ['<option value="">全部操作员</option>']
        .concat(state.operators.map((item) => `<option value="${item.value}">${escapeHtml(item.label)}</option>`));
    dom.filterOperator.innerHTML = options.join('');
    dom.operatorId.innerHTML = state.operators.map((item) => `<option value="${item.value}">${escapeHtml(item.label)}</option>`).join('');
}

async function loadDashboard() {
    setChartsLoading(true);
    const response = await fetchJson('/dashboard/summary');
    dom.statTotal.textContent = response.totalChecks;
    dom.statPass.textContent = response.passCount;
    dom.statFail.textContent = response.failCount;
    dom.statWarning.textContent = response.warningCount;
    dom.passRateBadge.textContent = `通过率 ${response.passRate}%`;
    renderTrendChart(response.dailyTrend || []);
    renderResultChart(response.resultDistribution || []);
    renderBarChart(dom.locationChart, '地点分布', response.topLocations || [], '#35b8b0');
    renderBarChart(dom.operatorChart, '操作员分布', response.topOperators || [], '#f4b860');
    setChartsLoading(false);
}

async function loadRecords() {
    renderRecordsSkeleton();
    const params = new URLSearchParams({
        page: state.recordsPage,
        size: state.recordsSize,
    });
    appendQuery(params, 'personName', dom.filterPerson.value.trim());
    appendQuery(params, 'location', dom.filterLocation.value.trim());
    appendQuery(params, 'itemType', dom.filterItemType.value.trim());
    appendQuery(params, 'result', dom.filterResult.value);
    appendQuery(params, 'operatorId', dom.filterOperator.value);
    const response = await fetchJson(`/security-checks?${params.toString()}`);
    renderRecords(response);
}

async function loadAuditLogsIfAllowed() {
    if (!state.user || !(state.user.role === 'ADMIN' || state.user.role === 'AUDITOR')) {
        return;
    }
    await loadAuditLogs();
}

async function loadAuditLogs() {
    renderAuditSkeleton();
    const params = new URLSearchParams({
        page: state.auditPage,
        size: state.auditSize,
    });
    const response = await fetchJson(`/audit-logs?${params.toString()}`);
    renderAuditLogs(response);
}

async function loadConfigsIfAllowed() {
    if (!state.user || state.user.role !== 'ADMIN') {
        return;
    }
    const response = await fetchJson('/configs');
    renderConfigs(response);
}

function renderRecords(pageData) {
    const rows = pageData.content || [];
    dom.recordsTbody.innerHTML = rows.length ? rows.map((item) => `
        <tr>
            <td>${item.id}</td>
            <td>${escapeHtml(item.personName)}</td>
            <td>${escapeHtml(item.itemType)}</td>
            <td>${formatDateTime(item.checkTime)}</td>
            <td>${escapeHtml(item.location)}</td>
            <td>${resultBadge(item.result)}</td>
            <td>${escapeHtml(item.operatorUsername || '')}</td>
            <td class="text-end">
                <button class="btn btn-sm me-2 action-btn-edit" data-action="edit" data-id="${item.id}">编辑</button>
                <button class="btn btn-sm btn-outline-danger action-btn-delete" data-action="delete" data-id="${item.id}">删除</button>
            </td>
        </tr>
    `).join('') : `<tr><td colspan="8" class="text-center text-secondary py-4">暂无安检记录</td></tr>`;
    dom.recordsMeta.textContent = `共 ${pageData.totalElements} 条记录，第 ${pageData.page + 1} / ${Math.max(pageData.totalPages, 1)} 页`;
    renderPagination(dom.pagination, pageData, (page) => {
        state.recordsPage = page;
        loadRecords();
    });
    bindRowActions();
}

function renderAuditLogs(pageData) {
    const rows = pageData.content || [];
    dom.auditTbody.innerHTML = rows.length ? rows.map((item) => `
        <tr>
            <td>${item.id}</td>
            <td>${escapeHtml(item.username)}</td>
            <td>${escapeHtml(item.action)}</td>
            <td>${escapeHtml(item.target)}</td>
            <td>${escapeHtml(item.ipAddress || '')}</td>
            <td>${formatDateTime(item.createdAt)}</td>
        </tr>
    `).join('') : `<tr><td colspan="6" class="text-center text-secondary py-4">暂无审计日志</td></tr>`;
    dom.auditMeta.textContent = `共 ${pageData.totalElements} 条日志，第 ${pageData.page + 1} / ${Math.max(pageData.totalPages, 1)} 页`;
    renderPagination(dom.auditPagination, pageData, (page) => {
        state.auditPage = page;
        loadAuditLogs();
    });
}

function renderConfigs(configs) {
    dom.configList.innerHTML = configs.length ? configs.map((item) => `
        <div class="config-item">
            <div>
                <div class="config-key">${escapeHtml(item.configKey)}</div>
                <div class="text-secondary small">最后更新：${formatDateTime(item.updatedAt)}</div>
            </div>
            <input class="form-control config-value" value="${escapeAttr(item.configValue)}" data-config-key="${escapeAttr(item.configKey)}">
            <button class="btn btn-primary" data-config-save="${escapeAttr(item.configKey)}">保存</button>
        </div>
    `).join('') : '<div class="text-secondary">暂无系统配置</div>';
    dom.configList.querySelectorAll('[data-config-save]').forEach((btn) => {
        btn.addEventListener('click', async () => {
            const key = btn.dataset.configSave;
            const input = dom.configList.querySelector(`[data-config-key="${cssEscape(key)}"]`);
            await fetchJson(`/configs/${encodeURIComponent(key)}`, {
                method: 'PUT',
                body: JSON.stringify({ configValue: input.value.trim() }),
            });
            showToast('配置已保存');
            await loadConfigsIfAllowed();
        });
    });
}

function renderTrendChart(points) {
    const chart = getChart(dom.trendChart);
    chart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: 30, right: 20, top: 40, bottom: 30, containLabel: true },
        xAxis: {
            type: 'category',
            data: points.map((item) => item.date),
            axisLabel: { color: '#91a4b7' },
        },
        yAxis: {
            type: 'value',
            axisLabel: { color: '#91a4b7' },
            splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
        },
        series: [{
            data: points.map((item) => item.value),
            type: 'line',
            smooth: true,
            symbolSize: 8,
            lineStyle: { color: '#35b8b0', width: 3 },
            areaStyle: { color: 'rgba(53,184,176,0.18)' },
            itemStyle: { color: '#35b8b0' },
        }],
    });
}

function renderResultChart(items) {
    const chart = getChart(dom.resultChart);
    chart.setOption({
        tooltip: { trigger: 'item' },
        legend: { top: 0, textStyle: { color: '#91a4b7' } },
        series: [{
            type: 'pie',
            radius: ['42%', '72%'],
            avoidLabelOverlap: false,
            itemStyle: { borderRadius: 12, borderColor: '#0b1522', borderWidth: 3 },
            label: { color: '#e5eef7' },
            data: items.map((item, index) => ({
                value: item.value,
                name: item.label,
                itemStyle: { color: ['#50d890', '#f66f6f', '#f4b860'][index] },
            })),
        }],
    });
}

function renderBarChart(container, title, items, color) {
    const chart = getChart(container);
    chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 24, right: 24, top: 38, bottom: 28, containLabel: true },
        xAxis: {
            type: 'value',
            axisLabel: { color: '#91a4b7' },
            splitLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
        },
        yAxis: {
            type: 'category',
            data: items.map((item) => item.label),
            axisLabel: { color: '#e5eef7' },
        },
        series: [{
            name: title,
            type: 'bar',
            data: items.map((item) => item.value),
            itemStyle: { color },
            barWidth: 16,
            label: { show: true, position: 'right', color: '#e5eef7' },
        }],
    });
}

async function openCreateModal() {
    await loadOperators();
    dom.recordModalTitle.textContent = '新增安检记录';
    dom.recordForm.reset();
    dom.recordId.value = '';
    dom.checkTime.value = nowForInput();
    dom.result.value = 'PASS';
    dom.recordModal.show();
}

async function bindRowActions() {
    dom.recordsTbody.querySelectorAll('[data-action="edit"]').forEach((btn) => {
        btn.addEventListener('click', () => editRecord(btn.dataset.id));
    });
    dom.recordsTbody.querySelectorAll('[data-action="delete"]').forEach((btn) => {
        btn.addEventListener('click', () => promptDelete(btn.dataset.id));
    });
}

async function editRecord(id) {
    const item = await fetchJson(`/security-checks/${id}`);
    await loadOperators();
    dom.recordModalTitle.textContent = `编辑安检记录 #${id}`;
    dom.recordId.value = item.id;
    dom.personName.value = item.personName || '';
    dom.idNumber.value = item.idNumber || '';
    dom.itemType.value = item.itemType || '';
    dom.checkTime.value = toDatetimeLocal(item.checkTime);
    dom.location.value = item.location || '';
    dom.result.value = item.result || 'PASS';
    dom.operatorId.value = item.operatorId || '';
    dom.remarks.value = item.remarks || '';
    dom.recordModal.show();
}

async function saveRecord() {
    const payload = {
        personName: dom.personName.value.trim(),
        idNumber: dom.idNumber.value.trim() || null,
        itemType: dom.itemType.value.trim(),
        checkTime: dom.checkTime.value ? `${dom.checkTime.value}:00` : null,
        location: dom.location.value.trim(),
        result: dom.result.value,
        operatorId: Number(dom.operatorId.value),
        remarks: dom.remarks.value.trim() || null,
    };
    if (!payload.personName || !payload.itemType || !payload.checkTime || !payload.location || !payload.operatorId) {
        showToast('请把必填项填写完整');
        return;
    }
    const id = dom.recordId.value;
    await fetchJson(id ? `/security-checks/${id}` : '/security-checks', {
        method: id ? 'PUT' : 'POST',
        body: JSON.stringify(payload),
    });
    dom.recordModal.hide();
    showToast(id ? '记录已更新' : '记录已新增');
    await Promise.all([loadDashboard(), loadRecords()]);
}

function promptDelete(id) {
    state.deleteId = id;
    dom.deleteText.textContent = `确认删除编号为 ${id} 的安检记录吗？删除后无法恢复。`;
    dom.deleteModal.show();
}

async function confirmDelete() {
    if (!state.deleteId) {
        return;
    }
    await fetchJson(`/security-checks/${state.deleteId}`, { method: 'DELETE' });
    dom.deleteModal.hide();
    showToast('记录已删除');
    state.deleteId = null;
    await Promise.all([loadDashboard(), loadRecords()]);
}

async function exportCurrentRecords() {
    const params = new URLSearchParams({
        page: state.recordsPage,
        size: 1000,
    });
    appendQuery(params, 'personName', dom.filterPerson.value.trim());
    appendQuery(params, 'location', dom.filterLocation.value.trim());
    appendQuery(params, 'itemType', dom.filterItemType.value.trim());
    appendQuery(params, 'result', dom.filterResult.value);
    appendQuery(params, 'operatorId', dom.filterOperator.value);
    const response = await fetch(`${apiBase}/security-checks/export?${params.toString()}`, {
        headers: {
            Authorization: `Bearer ${state.token}`,
        },
    });
    if (!response.ok) {
        throw new Error('导出失败');
    }
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = '安检记录导出.xlsx';
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    showToast('导出成功');
}

async function refreshAll() {
    const results = await Promise.allSettled([
        loadDashboard(),
        loadRecords(),
        loadAuditLogsIfAllowed(),
        loadConfigsIfAllowed(),
        loadOperators(),
    ]);
    const failed = results.find((item) => item.status === 'rejected');
    if (failed) {
        showToast(failed.reason.message || '部分数据刷新失败');
        return;
    }
    showToast('数据已刷新');
}

function renderPagination(container, pageData, onPageChange) {
    const totalPages = pageData.totalPages || 0;
    const current = pageData.page || 0;
    if (totalPages <= 1) {
        container.innerHTML = '';
        return;
    }
    const prevDisabled = current === 0 ? 'disabled' : '';
    const nextDisabled = current >= totalPages - 1 ? 'disabled' : '';
    container.innerHTML = `
        <li class="page-item ${prevDisabled}">
            <button class="page-link" data-page="${current - 1}" ${current === 0 ? 'disabled' : ''}>上一页</button>
        </li>
        ${Array.from({ length: totalPages }, (_, index) => `
            <li class="page-item ${index === current ? 'active' : ''}">
                <button class="page-link" data-page="${index}">${index + 1}</button>
            </li>
        `).join('')}
        <li class="page-item ${nextDisabled}">
            <button class="page-link" data-page="${current + 1}" ${current >= totalPages - 1 ? 'disabled' : ''}>下一页</button>
        </li>
    `;
    container.querySelectorAll('[data-page]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const page = Number(btn.dataset.page);
            if (Number.isNaN(page) || page < 0 || page >= totalPages) {
                return;
            }
            onPageChange(page);
        });
    });
}

function renderRecordsSkeleton() {
    dom.recordsTbody.innerHTML = Array.from({ length: 5 }, () => `
        <tr>
            <td colspan="8"><div class="skeleton" style="height: 48px;"></div></td>
        </tr>
    `).join('');
}

function renderAuditSkeleton() {
    dom.auditTbody.innerHTML = Array.from({ length: 5 }, () => `
        <tr>
            <td colspan="6"><div class="skeleton" style="height: 48px;"></div></td>
        </tr>
    `).join('');
}

function setChartsLoading(loading) {
    [dom.trendChart, dom.resultChart, dom.locationChart, dom.operatorChart].forEach((el) => {
        if (loading) {
            el.classList.add('skeleton');
        } else {
            el.classList.remove('skeleton');
        }
    });
}

function getChart(container) {
    if (!state.charts[container.id]) {
        state.charts[container.id] = echarts.init(container);
        window.addEventListener('resize', () => state.charts[container.id].resize());
    }
    return state.charts[container.id];
}

function switchTab(tabId, btn) {
    document.querySelectorAll('[data-tab]').forEach((item) => item.classList.remove('active'));
    document.querySelectorAll('.tab-panel').forEach((panel) => panel.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById(tabId).classList.add('active');
}

function showToast(message) {
    dom.toastBody.textContent = message;
    dom.toast.show();
}

function resultBadge(result) {
    const label = result === 'PASS' ? '通过' : result === 'FAIL' ? '失败' : '警告';
    const cls = result === 'PASS' ? 'result-pass' : result === 'FAIL' ? 'result-fail' : 'result-warning';
    return `<span class="result-badge ${cls}">${label}</span>`;
}

function roleLabel(role) {
    return ({ ADMIN: '管理员', OPERATOR: '操作员', AUDITOR: '审计员' })[role] || role;
}

function formatDateTime(value) {
    if (!value) {
        return '';
    }
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleString('zh-CN', { hour12: false });
}

function nowForInput() {
    const date = new Date();
    const pad = (num) => String(num).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function toDatetimeLocal(value) {
    if (!value) {
        return '';
    }
    const date = new Date(value);
    const pad = (num) => String(num).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function appendQuery(params, key, value) {
    if (value !== null && value !== undefined && value !== '') {
        params.append(key, value);
    }
}

function setLoading(button, loading) {
    button.disabled = loading;
    button.querySelector('.btn-text').classList.toggle('d-none', loading);
    button.querySelector('.btn-spinner').classList.toggle('d-none', !loading);
}

async function fetchJson(path, options = {}) {
    const response = await fetch(`${apiBase}${path}`, {
        headers: {
            'Content-Type': 'application/json',
            ...(state.token && options.auth !== false ? { Authorization: `Bearer ${state.token}` } : {}),
            ...(options.headers || {}),
        },
        ...options,
    });
    if (response.status === 401) {
        logoutSilently();
        showLogin();
        throw new Error('登录已过期，请重新登录');
    }
    const text = await response.text();
    let payload = null;
    if (text) {
        try {
            payload = JSON.parse(text);
        } catch (error) {
            payload = text;
        }
    }
    if (!response.ok) {
        throw new Error((payload && payload.message) || '请求失败');
    }
    if (payload && payload.success === false) {
        throw new Error(payload.message || '请求失败');
    }
    return payload && payload.data !== undefined ? payload.data : payload;
}

function readStoredUser() {
    const raw = localStorage.getItem('prismguard_user');
    if (!raw) {
        return null;
    }
    try {
        return JSON.parse(raw);
    } catch (error) {
        return null;
    }
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function escapeAttr(value) {
    return escapeHtml(value).replaceAll('`', '&#96;');
}

function cssEscape(value) {
    return value.replace(/["\\]/g, '\\$&');
}
