let statusChart, oeeChart;

function showSection(name, el) {
    document.querySelectorAll('.section').forEach(s => s.classList.remove('active'));
    document.getElementById('sec-' + name).classList.add('active');
    document.querySelectorAll('.sidebar .nav-link').forEach(a => a.classList.remove('active'));
    if (el) el.classList.add('active');
    refreshAll();
}

async function api(url, options = {}) {
    const res = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...options });
    if (!res.ok) {
        if (res.status === 403) alert('Access Denied: Your role does not have permission for this action.');
        throw new Error('HTTP ' + res.status);
    }
    const text = await res.text();
    return text ? JSON.parse(text) : null;
}

function statusBadge(s) {
    const colors = { RUNNING: 'success', IDLE: 'secondary', STOPPED: 'dark', MAINTENANCE: 'warning text-dark', FAULT: 'danger' };
    return `<span class="badge bg-${colors[s] || 'info'}">${s}</span>`;
}

async function loadCurrentUser() {
    const me = await api('/api/me');
    document.getElementById('currentUserBadge').textContent = `${me.username} (${me.roles.join(', ').replaceAll('ROLE_', '')})`;
}

async function refreshAll() {
    const [dash, machines, prod, downtime, maint, alerts, oee, parts] = await Promise.all([
        api('/api/dashboard'), api('/api/machines'), api('/api/production'),
        api('/api/downtime'), api('/api/maintenance'), api('/api/alerts'),
        api('/api/analytics/oee'), api('/api/spare-parts')
    ]);

    document.getElementById('alertCountBadge').textContent = dash.activeAlerts;

    const kpis = [
        ['Total Machines', dash.totalMachines, 'primary'],
        ['Running', dash.runningMachines, 'success'],
        ['Maintenance / Fault', `${dash.maintenanceMachines} / ${dash.faultMachines}`, 'danger'],
        ['Production', `${dash.totalProduction} / ${dash.productionTarget} (${dash.completionPercentage}%)`, 'info'],
        ['Total Downtime', `${dash.totalDowntimeMinutes} min`, 'warning'],
        ['Active Alerts', dash.activeAlerts, 'dark']
    ];
    document.getElementById('kpiCards').innerHTML = kpis.map(([label, val, color]) => `
        <div class="col-md-2"><div class="card kpi-card p-3 border-start border-4 border-${color}">
            <small class="text-muted">${label}</small><h5 class="mb-0 fw-bold">${val}</h5>
        </div></div>`).join('');

    const statusData = [dash.runningMachines, dash.idleMachines, dash.stoppedMachines, dash.maintenanceMachines, dash.faultMachines];
    if (statusChart) statusChart.destroy();
    statusChart = new Chart(document.getElementById('statusChart'), {
        type: 'doughnut',
        data: { labels: ['Running', 'Idle', 'Stopped', 'Maintenance', 'Fault'],
                datasets: [{ data: statusData, backgroundColor: ['#198754', '#6c757d', '#212529', '#ffc107', '#dc3545'] }] }
    });

    if (oeeChart) oeeChart.destroy();
    oeeChart = new Chart(document.getElementById('oeeChart'), {
        type: 'bar',
        data: { labels: oee.map(x => x.machineCode),
                datasets: [{ label: 'OEE %', data: oee.map(x => x.oee), backgroundColor: '#0d6efd' }] },
        options: { scales: { y: { beginAtZero: true, max: 100 } } }
    });

    const optionsHtml = machines.map(m => `<option value="${m.id}">${m.machineCode} - ${m.name}</option>`).join('');
    document.querySelectorAll('.machine-select').forEach(sel => sel.innerHTML = optionsHtml);

    document.getElementById('machinesTable').innerHTML = machines.map(m => `
        <tr>
            <td><strong>${m.machineCode}</strong></td><td>${m.name}</td><td>${m.department}</td>
            <td class="${m.temperature > m.maxTempThreshold ? 'text-danger fw-bold' : ''}">${m.temperature} / ${m.maxTempThreshold}</td>
            <td>${statusBadge(m.status)}</td>
            <td>
                <select class="form-select form-select-sm d-inline w-auto" onchange="updateStatus(${m.id}, this.value)">
                    ${['RUNNING','IDLE','STOPPED','MAINTENANCE','FAULT'].map(st => `<option ${st===m.status?'selected':''}>${st}</option>`).join('')}
                </select>
            </td>
        </tr>`).join('');

    document.getElementById('productionTable').innerHTML = prod.map(p => {
        const pct = p.targetQuantity > 0 ? ((p.actualQuantity * 100) / p.targetQuantity).toFixed(1) : 0;
        return `<tr><td>${p.productionDate}</td><td>${p.machineCode} - ${p.machineName}</td>
            <td>${p.targetQuantity}</td><td>${p.actualQuantity}</td><td>${p.defectiveQuantity}</td><td><strong>${pct}%</strong></td></tr>`;
    }).join('');

    document.getElementById('downtimeTable').innerHTML = downtime.map(d => `
        <tr><td>${d.machineCode} - ${d.machineName}</td><td>${d.failureDescription}</td><td>${d.downtimeMinutes}</td>
            <td><span class="badge bg-${d.status==='RECOVERED'?'success':'danger'}">${d.status}</span></td>
            <td>${d.status!=='RECOVERED'?`<button class="btn btn-sm btn-success" onclick="recoverDowntime(${d.id})">Mark Recovered</button>`:'-'}</td></tr>`).join('');

    document.getElementById('maintenanceTable').innerHTML = maint.map(m => `
        <tr><td>${m.machineCode}</td><td>${m.type}</td><td>${m.technicianName}</td><td>${m.scheduledDate}</td>
            <td>${m.repairDetails||''}</td><td><span class="badge bg-${m.status==='COMPLETED'?'success':'warning text-dark'}">${m.status}</span></td>
            <td>${m.status!=='COMPLETED'?`<button class="btn btn-sm btn-primary" onclick="completeMaint(${m.id})">Complete</button>`:'-'}</td></tr>`).join('');

    document.getElementById('alertsTable').innerHTML = alerts.map(a => `
        <tr class="${!a.resolved && a.severity==='CRITICAL' ? 'table-danger' : ''}">
            <td>${a.createdAt.replace('T',' ').substring(0,19)}</td><td>${a.machineCode}</td>
            <td><span class="badge bg-${a.severity==='CRITICAL'?'danger':'warning text-dark'}">${a.severity}</span></td>
            <td>${a.message}</td>
            <td>${a.resolved ? '<span class="badge bg-secondary">Resolved</span>' : `<button class="btn btn-sm btn-outline-success" onclick="resolveAlert(${a.id})">Resolve</button>`}</td>
        </tr>`).join('');

    document.getElementById('oeeTable').innerHTML = oee.map(x => `
        <tr><td>${x.machineCode}</td><td>${x.machineName}</td><td>${x.availability}%</td>
            <td>${x.downtimePercentage}%</td><td>${x.performance}%</td><td>${x.quality}%</td>
            <td><strong>${x.oee}%</strong></td></tr>`).join('');

    document.getElementById('partsTable').innerHTML = parts.map(p => `
        <tr class="${p.availableQuantity < p.minimumStock ? 'table-warning' : ''}">
            <td>${p.partCode}</td><td>${p.name}</td><td>${p.supplier||''}</td>
            <td><strong>${p.availableQuantity}</strong></td><td>${p.minimumStock}</td>
            <td><button class="btn btn-sm btn-outline-danger" onclick="consumePart(${p.id})">Use 1 Unit</button></td>
        </tr>`).join('');

    try {
        const users = await api('/api/users');
        document.getElementById('usersTable').innerHTML = users.map(u => `
            <tr><td>${u.username}</td><td>${u.fullName}</td><td>${u.role}</td><td>${u.active}</td>
                <td><button class="btn btn-sm btn-outline-secondary" onclick="toggleUser(${u.id})">Toggle Active</button></td></tr>`).join('');
    } catch (_) {}

    try {
        const logs = await api('/api/audit-logs');
        document.getElementById('auditTable').innerHTML = logs.map(l => `
            <tr><td>${l.timestamp.replace('T',' ').substring(0,19)}</td><td>${l.username}</td>
                <td>${l.module}</td><td>${l.action}</td><td>${l.details}</td></tr>`).join('');
    } catch (_) {}
}

async function updateStatus(id, status) { await api(`/api/machines/${id}/status?status=${status}`, { method: 'PUT' }); refreshAll(); }
async function recoverDowntime(id) { await api(`/api/downtime/${id}/recover`, { method: 'PUT' }); refreshAll(); }
async function completeMaint(id) { await api(`/api/maintenance/${id}/complete`, { method: 'PUT' }); refreshAll(); }
async function resolveAlert(id) { await api(`/api/alerts/${id}/resolve`, { method: 'PUT' }); refreshAll(); }
async function consumePart(id) { await api(`/api/spare-parts/${id}/consume?qty=1`, { method: 'PUT' }); refreshAll(); }
async function toggleUser(id) { await api(`/api/users/${id}/toggle`, { method: 'PUT' }); refreshAll(); }

function bindForm(formId, url) {
    document.getElementById(formId).addEventListener('submit', async e => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(e.target).entries());
        await api(url, { method: 'POST', body: JSON.stringify(data) });
        e.target.reset();
        refreshAll();
    });
}

bindForm('machineForm', '/api/machines');
bindForm('productionForm', '/api/production');
bindForm('downtimeForm', '/api/downtime');
bindForm('maintenanceForm', '/api/maintenance');
bindForm('partForm', '/api/spare-parts');
bindForm('userForm', '/api/users');

loadCurrentUser();
refreshAll();
setInterval(refreshAll, 10000);
