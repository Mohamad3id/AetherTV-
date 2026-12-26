const express = require('express');
const cors = require('cors');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const app = express();
const PORT = process.env.PORT || 3000;
const ADMIN_API_KEY = process.env.ADMIN_API_KEY || '';
const DATA_DIR = path.join(__dirname, 'data');
const DB_FILE = path.join(DATA_DIR, 'store.json');

app.use(cors());
app.use(express.json({ limit: '2mb' }));
app.use(express.static(path.join(__dirname, 'public')));

function loadStore() {
  if (!fs.existsSync(DATA_DIR)) fs.mkdirSync(DATA_DIR, { recursive: true });
  if (!fs.existsSync(DB_FILE)) {
    const initial = {
      servers: [],
      resellers: [],
      subscribers: [],
      devices: [],
      announcements: [],
      releases: [
        {
          versionName: '1.0.0',
          versionCode: 1,
          channel: 'stable',
          releaseDate: '2026-12-24',
          notesAr: 'الإصدار الأول: واجهة سينمائية، دعم Xtream وM3U، شاشة توقف لأحدث الإضافات، ومشغل Media3.',
          notesEn: 'Initial release with cinematic UI, Xtream & M3U engine, ambient screensaver, and Media3 player.',
          downloadUrl: '',
          sizeMb: 22.4
        }
      ]
    };
    fs.writeFileSync(DB_FILE, JSON.stringify(initial, null, 2));
    return initial;
  }
  return JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
}

function saveStore(data) {
  if (!fs.existsSync(DATA_DIR)) fs.mkdirSync(DATA_DIR, { recursive: true });
  fs.writeFileSync(DB_FILE, JSON.stringify(data, null, 2));
}

function requireAuth(req, res, next) {
  if (!ADMIN_API_KEY) return next();
  const provided = req.headers['x-api-key'] || req.query.apiKey || '';
  if (provided === ADMIN_API_KEY) return next();
  return res.status(401).json({ error: 'Unauthorized: invalid x-api-key' });
}

// Public Health & Update Manifest (consumed by the Android app)
app.get('/api/health', (_req, res) => {
  res.json({ status: 'ok', service: 'aethertv-admin-panel', time: new Date().toISOString() });
});

app.get('/api/updates/manifest', (req, res) => {
  const store = loadStore();
  const channel = req.query.channel || 'stable';
  const filtered = channel === 'beta'
    ? store.releases
    : store.releases.filter(r => r.channel === 'stable');
  res.json({
    updatedAt: new Date().toISOString(),
    channel,
    releases: (filtered.length ? filtered : store.releases).sort((a, b) => b.versionCode - a.versionCode)
  });
});

app.get('/api/announcements/public', (_req, res) => {
  const store = loadStore();
  res.json({ announcements: store.announcements.slice(0, 10) });
});

// Admin Overview Stats
app.get('/api/stats', requireAuth, (_req, res) => {
  const store = loadStore();
  const activeSubs = store.subscribers.filter(s => s.status === 'active').length;
  res.json({
    serversCount: store.servers.length,
    resellersCount: store.resellers.length,
    subscribersCount: store.subscribers.length,
    activeSubscribers: activeSubs,
    releasesCount: store.releases.length
  });
});

// Servers CRUD
app.get('/api/servers', requireAuth, (_req, res) => res.json(loadStore().servers));
app.post('/api/servers', requireAuth, (req, res) => {
  const store = loadStore();
  const { name, type, host, note } = req.body || {};
  if (!name || !host) return res.status(400).json({ error: 'name and host required' });
  const item = { id: crypto.randomUUID(), name, type: type || 'XTREAM', host, note: note || '', createdAt: new Date().toISOString() };
  store.servers.unshift(item);
  saveStore(store);
  res.status(201).json(item);
});
app.delete('/api/servers/:id', requireAuth, (req, res) => {
  const store = loadStore();
  store.servers = store.servers.filter(x => x.id !== req.params.id);
  saveStore(store);
  res.json({ ok: true });
});

// Resellers CRUD
app.get('/api/resellers', requireAuth, (_req, res) => res.json(loadStore().resellers));
app.post('/api/resellers', requireAuth, (req, res) => {
  const store = loadStore();
  const { name, email, credits } = req.body || {};
  if (!name) return res.status(400).json({ error: 'name required' });
  const item = { id: crypto.randomUUID(), name, email: email || '', credits: Number(credits || 0), activeClients: 0, createdAt: new Date().toISOString() };
  store.resellers.unshift(item);
  saveStore(store);
  res.status(201).json(item);
});
app.delete('/api/resellers/:id', requireAuth, (req, res) => {
  const store = loadStore();
  store.resellers = store.resellers.filter(x => x.id !== req.params.id);
  saveStore(store);
  res.json({ ok: true });
});

// Subscribers CRUD
app.get('/api/subscribers', requireAuth, (_req, res) => res.json(loadStore().subscribers));
app.post('/api/subscribers', requireAuth, (req, res) => {
  const store = loadStore();
  const { username, serverName, planDays, maxConnections, resellerName } = req.body || {};
  if (!username) return res.status(400).json({ error: 'username required' });
  const days = Number(planDays || 30);
  const expiry = new Date(Date.now() + days * 86400 * 1000).toISOString().slice(0, 10);
  const item = {
    id: crypto.randomUUID(),
    username,
    serverName: serverName || 'Primary',
    resellerName: resellerName || 'Admin',
    maxConnections: Number(maxConnections || 1),
    status: 'active',
    expiryDate: expiry,
    createdAt: new Date().toISOString()
  };
  store.subscribers.unshift(item);
  saveStore(store);
  res.status(201).json(item);
});
app.patch('/api/subscribers/:id/toggle', requireAuth, (req, res) => {
  const store = loadStore();
  const target = store.subscribers.find(s => s.id === req.params.id);
  if (!target) return res.status(404).json({ error: 'Not found' });
  target.status = target.status === 'active' ? 'suspended' : 'active';
  saveStore(store);
  res.json(target);
});
app.delete('/api/subscribers/:id', requireAuth, (req, res) => {
  const store = loadStore();
  store.subscribers = store.subscribers.filter(x => x.id !== req.params.id);
  saveStore(store);
  res.json({ ok: true });
});

// Releases CRUD (powers Android app Update Center & Rollback History!)
app.get('/api/releases', requireAuth, (_req, res) => res.json(loadStore().releases));
app.post('/api/releases', requireAuth, (req, res) => {
  const store = loadStore();
  const { versionName, versionCode, channel, notesAr, notesEn, downloadUrl, sizeMb } = req.body || {};
  if (!versionName || !versionCode) return res.status(400).json({ error: 'versionName and versionCode required' });
  const item = {
    versionName,
    versionCode: Number(versionCode),
    channel: channel || 'stable',
    releaseDate: new Date().toISOString().slice(0, 10),
    notesAr: notesAr || '',
    notesEn: notesEn || '',
    downloadUrl: downloadUrl || '',
    sizeMb: Number(sizeMb || 24.0)
  };
  store.releases = [item, ...store.releases.filter(r => r.versionCode !== item.versionCode)];
  saveStore(store);
  res.status(201).json(item);
});

// Device / MAC Address Activation API (consumed by Android app LoginScreen)
app.post('/api/devices/register', (req, res) => {
  const store = loadStore();
  if (!Array.isArray(store.devices)) store.devices = [];
  const { mac, deviceKey } = req.body || {};
  if (!mac || !deviceKey) return res.status(400).json({ error: 'mac and deviceKey required' });
  const existing = store.devices.find(d => d.mac === mac && d.deviceKey === deviceKey);
  if (existing) {
    return res.json({ status: existing.status, mac: existing.mac });
  }
  const device = {
    id: crypto.randomUUID(),
    mac,
    deviceKey,
    status: 'pending',
    allowManualEntry: true,
    serverName: '',
    serverUrl: 'http://r9r.link:2082',
    username: '',
    password: '',
    m3uUrl: '',
    createdAt: new Date().toISOString()
  };
  store.devices.unshift(device);
  saveStore(store);
  res.status(201).json({ status: device.status, mac: device.mac });
});

app.get('/api/devices/activate', (req, res) => {
  const store = loadStore();
  const list = Array.isArray(store.devices) ? store.devices : [];
  const mac = String(req.query.mac || '').trim();
  const key = String(req.query.key || '').trim();
  const found = list.find(d => d.mac.toLowerCase() === mac.toLowerCase() && d.deviceKey.toLowerCase() === key.toLowerCase());
  if (!found) {
    return res.json({ status: 'pending', allowManualEntry: true, message: 'Device not registered yet' });
  }
  res.json({
    status: found.status,
    allowManualEntry: found.allowManualEntry !== false,
    serverName: found.serverName || '',
    serverUrl: found.serverUrl || '',
    username: found.username || '',
    password: found.password || '',
    m3uUrl: found.m3uUrl || ''
  });
});

app.get('/api/devices', requireAuth, (_req, res) => {
  const store = loadStore();
  res.json(Array.isArray(store.devices) ? store.devices : []);
});

app.post('/api/devices', requireAuth, (req, res) => {
  const store = loadStore();
  if (!Array.isArray(store.devices)) store.devices = [];
  const { mac, deviceKey, status, serverName, serverUrl, username, password, m3uUrl } = req.body || {};
  if (!mac || !deviceKey) return res.status(400).json({ error: 'mac and deviceKey required' });
  const existingIdx = store.devices.findIndex(d => d.mac === mac);
  const entry = {
    id: existingIdx >= 0 ? store.devices[existingIdx].id : crypto.randomUUID(),
    mac,
    deviceKey,
    status: status || 'approved',
    allowManualEntry: true,
    serverName: serverName || '',
    serverUrl: serverUrl || 'http://r9r.link:2082',
    username: username || '',
    password: password || '',
    m3uUrl: m3uUrl || '',
    createdAt: new Date().toISOString()
  };
  if (existingIdx >= 0) store.devices[existingIdx] = entry; else store.devices.unshift(entry);
  saveStore(store);
  res.status(201).json(entry);
});

app.patch('/api/devices/:id/approve', requireAuth, (req, res) => {
  const store = loadStore();
  const list = Array.isArray(store.devices) ? store.devices : [];
  const dev = list.find(d => d.id === req.params.id);
  if (!dev) return res.status(404).json({ error: 'Not found' });
  dev.status = dev.status === 'approved' ? 'blocked' : 'approved';
  saveStore(store);
  res.json(dev);
});

app.delete('/api/devices/:id', requireAuth, (req, res) => {
  const store = loadStore();
  store.devices = (store.devices || []).filter(d => d.id !== req.params.id);
  saveStore(store);
  res.json({ ok: true });
});

app.get('*', (_req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

app.listen(PORT, () => {
  console.log(`AetherTV Admin Panel running on port ${PORT}`);
});
