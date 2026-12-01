let role = '';
let lineChart, pieChart;

async function api(url, opts) {
  const r = await fetch(url, opts);
  if (r.redirected && r.url.includes('login')) { location.href = '/login.html'; return null; }
  if (!r.ok) throw new Error('HTTP ' + r.status);
  return r.json();
}

async function init() {
  const me = await api('/api/me');
  if (!me) return;
  role = me.role;
  document.getElementById('who').textContent = me.username + ' (' + me.role + ')';
  if (role === 'ANALYST') document.getElementById('simPanel').style.display = 'none';
  if (role === 'OPERATOR') document.getElementById('chatPanel').style.display = 'none';

  lineChart = new Chart(document.getElementById('lineChart'), {
    type: 'line',
    data: { labels: [], datasets: [{ label: 'Packet rate', data: [], borderColor: '#38bdf8', tension: 0.3, pointBackgroundColor: [] }] },
    options: { animation: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true } } }
  });
  pieChart = new Chart(document.getElementById('pieChart'), {
    type: 'doughnut',
    data: { labels: ['DoS', 'FDI', 'Unauthorized'], datasets: [{ data: [0, 0, 0], backgroundColor: ['#ef4444', '#f59e0b', '#a855f7'] }] }
  });

  addMsg('bot', 'Hi! Ask me about alerts, nodes, or how to mitigate an attack.');
  refresh();
  setInterval(refresh, 3000);
}

async function refresh() {
  try {
    const s = await api('/api/stats');
    if (!s) return;
    document.getElementById('scanned').textContent = s.scanned;
    document.getElementById('total').textContent = s.totalAlerts;
    document.getElementById('acc').textContent = s.modelAccuracy + '%';
    const b = s.byType;
    document.getElementById('split').textContent = b.DOS + ' / ' + b.FDI + ' / ' + b.UNAUTHORIZED;
    pieChart.data.datasets[0].data = [b.DOS, b.FDI, b.UNAUTHORIZED];
    pieChart.update();

    const colors = { NORMAL: '#22c55e', DOS: '#ef4444', FDI: '#f59e0b', UNAUTHORIZED: '#a855f7' };
    lineChart.data.labels = s.recentTraffic.map(p => 'N' + p.node);
    lineChart.data.datasets[0].data = s.recentTraffic.map(p => p.packetRate);
    lineChart.data.datasets[0].pointBackgroundColor = s.recentTraffic.map(p => colors[p.label]);
    lineChart.data.datasets[0].pointRadius = 5;
    lineChart.update();
    loadAlerts();
  } catch (e) { console.error(e); }
}

async function loadAlerts() {
  const sev = document.getElementById('sevFilter').value;
  const list = await api('/api/alerts?limit=30' + (sev ? '&severity=' + sev : ''));
  if (!list) return;
  const body = document.getElementById('alertBody');
  body.innerHTML = '';
  const canEdit = role === 'ADMIN' || role === 'ANALYST';
  list.forEach(a => {
    const tr = document.createElement('tr');
    const t = new Date(a.createdAt).toLocaleTimeString();
    tr.innerHTML = '<td>' + a.id + '</td><td>' + a.nodeId + '</td><td>' + a.attackType + '</td>' +
      '<td><span class="sev ' + a.severity + '">' + a.severity + '</span></td>' +
      '<td>' + Math.round(a.confidence * 100) + '%</td><td>' + t + '</td><td></td>';
    const cell = tr.lastChild;
    if (canEdit) {
      const sel = document.createElement('select');
      ['OPEN', 'INVESTIGATING', 'RESOLVED'].forEach(st => {
        const o = document.createElement('option'); o.value = o.textContent = st;
        if (st === a.status) o.selected = true; sel.appendChild(o);
      });
      sel.onchange = () => api('/api/alerts/' + a.id + '/status', {
        method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: sel.value })
      });
      cell.appendChild(sel);
    } else cell.textContent = a.status;
    body.appendChild(tr);
  });
}

async function sim(type) {
  const r = await api('/api/simulate/' + type, { method: 'POST' });
  if (r) document.getElementById('simResult').textContent =
    'Injected ' + type + ' → detected as ' + r.detectedAs + ' (' + Math.round(r.confidence * 100) + '%)';
  refresh();
}

function addMsg(who, text) {
  const d = document.createElement('div');
  d.className = 'msg ' + who; d.textContent = text;
  const log = document.getElementById('chatLog');
  log.appendChild(d); log.scrollTop = log.scrollHeight;
}

async function sendChat() {
  const inp = document.getElementById('chatInput');
  const q = inp.value.trim();
  if (!q) return;
  addMsg('user', q); inp.value = '';
  addMsg('bot', '...');
  const log = document.getElementById('chatLog');
  try {
    const r = await api('/api/chat', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ message: q }) });
    log.lastChild.textContent = r.reply;
  } catch (e) { log.lastChild.textContent = 'Error contacting assistant.'; }
}

init();
