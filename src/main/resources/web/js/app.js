/* =====================================================================
   Agriculture Supply Chain Management System
   app.js - shared helpers: layout, API calls, toasts, modals, formatting
   ===================================================================== */

/* ---------------------------------------------------------------------
   SVG icons (inline so the app works with no network connection)
   --------------------------------------------------------------------- */
const ICONS = {
    dashboard: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M9.5 21v-6h5v6"/>',
    farmer: '<circle cx="12" cy="7.5" r="3.4"/><path d="M4.5 21c0-4.1 3.4-7.4 7.5-7.4s7.5 3.3 7.5 7.4"/>',
    crop: '<path d="M12 21V9"/><path d="M12 9c0-3 2-6 6-6 0 4-2.5 6-6 6z"/><path d="M12 12C12 9.5 10 7 6.5 7c0 3.5 2.2 5 5.5 5z"/>',
    production: '<path d="M3 7.5 12 3l9 4.5-9 4.5z"/><path d="M3 12l9 4.5 9-4.5"/><path d="M3 16.5 12 21l9-4.5"/>',
    buyer: '<path d="M4 7h16l-1.6 9.3a2 2 0 0 1-2 1.7H7.6a2 2 0 0 1-2-1.7z"/><path d="M9 7V5a3 3 0 0 1 6 0v2"/>',
    order: '<path d="M8 4h11l2 3v13H8z"/><path d="M8 4 6 7v13h2"/><path d="M11 10h6"/><path d="M11 14h6"/>',
    transport: '<path d="M2 8h11v8H2z"/><path d="M13 11h4l4 3.5V16h-8z"/><circle cx="6" cy="18.5" r="1.8"/><circle cx="17.5" cy="18.5" r="1.8"/>',
    reports: '<path d="M4 20V4"/><path d="M4 20h16"/><rect x="7.5" y="12" width="3" height="5"/><rect x="12.5" y="8.5" width="3" height="8.5"/><rect x="17.5" y="5.5" width="3" height="11.5"/>',
    search: '<circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 4.5 4.5"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    edit: '<path d="M4 20h4l10-10-4-4L4 16z"/><path d="m14.5 5.5 4 4"/>',
    trash: '<path d="M4 7h16"/><path d="M9 7V5h6v2"/><path d="M6 7l1 13h10l1-13"/>',
    close: '<path d="M6 6l12 12M18 6 6 18"/>',
    leaf: '<path d="M20 4C10 4 4 9 4 17v3"/><path d="M20 4c0 9-5 13-13 13"/>',
    box: '<path d="M3 7.5 12 3l9 4.5v9L12 21l-9-4.5z"/><path d="M3 7.5 12 12l9-4.5M12 12v9"/>',
};

function icon(name, size = 17) {
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none"
        stroke="currentColor" stroke-width="1.7" stroke-linecap="round"
        stroke-linejoin="round">${ICONS[name] || ''}</svg>`;
}

/* ---------------------------------------------------------------------
   Layout
   --------------------------------------------------------------------- */
const Layout = {
    nav: [
        { group: 'Overview', items: [
            { id: 'dashboard', label: 'Dashboard', href: '/', icon: 'dashboard' },
        ]},
        { group: 'Master Data', items: [
            { id: 'farmers', label: 'Farmers', href: '/farmers.html', icon: 'farmer' },
            { id: 'crops', label: 'Crops', href: '/crops.html', icon: 'crop' },
            { id: 'buyers', label: 'Buyers', href: '/buyers.html', icon: 'buyer' },
        ]},
        { group: 'Transactions', items: [
            { id: 'production', label: 'Production', href: '/production.html', icon: 'production' },
            { id: 'orders', label: 'Orders', href: '/orders.html', icon: 'order' },
            { id: 'transport', label: 'Transport', href: '/transport.html', icon: 'transport' },
        ]},
        { group: 'Analysis', items: [
            { id: 'reports', label: 'Reports', href: '/reports.html', icon: 'reports' },
        ]},
    ],

    mount(pageId) {
        const sidebar = document.getElementById('sidebar');
        if (sidebar) {
            let html = `
                <div class="brand">
                    <div class="brand-mark">${icon('leaf', 21)}</div>
                    <div class="brand-text">
                        <strong>Agri Supply Chain</strong>
                        <span>Farmer to Consumer</span>
                    </div>
                </div>`;
            for (const group of this.nav) {
                html += `<div class="nav-group-label">${group.group}</div>`;
                for (const item of group.items) {
                    const active = item.id === pageId ? ' active' : '';
                    html += `<a class="nav-item${active}" href="${item.href}">
                        ${icon(item.icon)}<span>${item.label}</span></a>`;
                }
            }
            html += `<div class="sidebar-foot">
                VP KBIET Baramati<br>DBMS Mini Project &middot; 2026-27
            </div>`;
            sidebar.innerHTML = html;
        }

        if (!document.getElementById('toasts')) {
            const t = document.createElement('div');
            t.id = 'toasts';
            document.body.appendChild(t);
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                document.querySelectorAll('.modal.open').forEach((m) => m.classList.remove('open'));
            }
        });
    },
};

/* ---------------------------------------------------------------------
   HTTP
   --------------------------------------------------------------------- */
async function api(path, options = {}) {
    const { method = 'GET', body } = options;
    const init = { method, headers: {} };

    if (body) {
        init.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
        init.body = new URLSearchParams(body).toString();
    }

    let res;
    try {
        res = await fetch(path, init);
    } catch (e) {
        throw new Error('Cannot reach the server. Is it still running?');
    }

    const text = await res.text();
    let data = null;
    if (text) {
        try { data = JSON.parse(text); } catch { data = null; }
    }

    if (!res.ok) {
        const message = (data && data.error) || `Request failed (HTTP ${res.status})`;
        throw new Error(message);
    }
    return data;
}

/* ---------------------------------------------------------------------
   Toast notifications
   --------------------------------------------------------------------- */
function toast(message, type = 'success', ms = 3400) {
    const host = document.getElementById('toasts');
    if (!host) { return; }
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    host.appendChild(el);
    setTimeout(() => {
        el.style.transition = 'opacity .25s';
        el.style.opacity = '0';
        setTimeout(() => el.remove(), 260);
    }, ms);
}

/* ---------------------------------------------------------------------
   Modal helpers
   --------------------------------------------------------------------- */
function openModal(id) {
    const m = document.getElementById(id);
    if (m) { m.classList.add('open'); }
}
function closeModal(id) {
    const m = document.getElementById(id);
    if (m) { m.classList.remove('open'); }
}
function wireModalDismiss() {
    document.querySelectorAll('.modal').forEach((modal) => {
        modal.addEventListener('click', (e) => {
            if (e.target === modal) { modal.classList.remove('open'); }
        });
        modal.querySelectorAll('[data-close]').forEach((btn) => {
            btn.addEventListener('click', () => modal.classList.remove('open'));
        });
    });
}

/** Promise-based confirmation dialog. Resolves true when confirmed. */
function confirmAction({ title = 'Are you sure?', message = '', confirmText = 'Delete' }) {
    return new Promise((resolve) => {
        const wrap = document.createElement('div');
        wrap.className = 'modal open';
        wrap.innerHTML = `
            <div class="modal-box" style="max-width:430px">
                <div class="modal-head"><h2>${escapeHtml(title)}</h2></div>
                <div class="modal-body"><p class="soft">${escapeHtml(message)}</p></div>
                <div class="modal-foot">
                    <button class="btn btn-ghost" data-no>Cancel</button>
                    <button class="btn btn-danger" data-yes>${escapeHtml(confirmText)}</button>
                </div>
            </div>`;
        document.body.appendChild(wrap);

        const finish = (result) => { wrap.remove(); resolve(result); };
        wrap.querySelector('[data-yes]').addEventListener('click', () => finish(true));
        wrap.querySelector('[data-no]').addEventListener('click', () => finish(false));
        wrap.addEventListener('click', (e) => { if (e.target === wrap) { finish(false); } });
        document.addEventListener('keydown', function onKey(e) {
            if (e.key === 'Escape') { document.removeEventListener('keydown', onKey); finish(false); }
        });
    });
}

/* ---------------------------------------------------------------------
   Formatting
   --------------------------------------------------------------------- */
function escapeHtml(value) {
    return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function num(value) {
    const n = Number(value ?? 0);
    if (!isFinite(n)) { return escapeHtml(value); }
    return n.toLocaleString('en-IN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
}

function qty(value) {
    const n = Number(value ?? 0);
    return n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

function dateStr(value) {
    if (!value) { return '&mdash;'; }
    const d = new Date(value + (String(value).length === 10 ? 'T00:00:00' : ''));
    if (isNaN(d)) { return escapeHtml(value); }
    return `${d.getDate()} ${MONTHS[d.getMonth()]} ${d.getFullYear()}`;
}

function today() {
    const d = new Date();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${m}-${day}`;
}

/* ---------------------------------------------------------------------
   Badges
   --------------------------------------------------------------------- */
const STATUS_CLASS = {
    Pending: 'amber',
    Confirmed: 'blue',
    Shipped: 'violet',
    Delivered: 'green',
    Cancelled: 'red',
    Failed: 'red',
    'In Transit': 'blue',
};

function badge(text) {
    const cls = STATUS_CLASS[text] || 'grey';
    return `<span class="badge ${cls}">${escapeHtml(text)}</span>`;
}

/* ---------------------------------------------------------------------
   Table helpers
   --------------------------------------------------------------------- */
function setLoading(tbody, columns) {
    tbody.innerHTML = `<tr><td colspan="${columns}" class="loading-row">
        <span class="spinner"></span>Loading records...</td></tr>`;
}

function emptyState(columns, title = 'No records yet', message = 'Add your first record to get started.') {
    return `<tr><td colspan="${columns}">
        <div class="empty">
            ${icon('box', 34)}
            <h3>${escapeHtml(title)}</h3>
            <p>${escapeHtml(message)}</p>
        </div>
    </td></tr>`;
}

/* ---------------------------------------------------------------------
   Form helpers
   --------------------------------------------------------------------- */
function readForm(form) {
    const out = {};
    new FormData(form).forEach((value, key) => {
        out[key] = typeof value === 'string' ? value.trim() : value;
    });
    return out;
}

function fillForm(form, data) {
    Object.entries(data).forEach(([key, value]) => {
        const field = form.elements.namedItem(key);
        if (field) { field.value = value ?? ''; }
    });
}

function fillSelect(select, items, { placeholder = 'Select...', keep } = {}) {
    const previous = keep !== undefined ? keep : select.value;
    select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>`
        + items.map((i) => `<option value="${i.id}">${escapeHtml(i.label)}</option>`).join('');
    if (previous && [...select.options].some((o) => o.value === String(previous))) {
        select.value = String(previous);
    }
}

function debounce(fn, wait = 300) {
    let timer;
    return (...args) => {
        clearTimeout(timer);
        timer = setTimeout(() => fn(...args), wait);
    };
}

/** Runs a submit handler while showing a busy state on the button. */
async function withBusy(button, task) {
    const original = button.innerHTML;
    button.disabled = true;
    button.innerHTML = '<span class="spinner"></span>Saving...';
    try {
        await task();
    } finally {
        button.disabled = false;
        button.innerHTML = original;
    }
}

/* ---------------------------------------------------------------------
   Sidebar render on load
   --------------------------------------------------------------------- */
document.addEventListener('DOMContentLoaded', () => {
    Layout.mount(document.body.dataset.page || '');
    wireModalDismiss();
});
