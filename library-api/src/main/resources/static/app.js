/*
 * Уеб интерфейс на „Библиотека“.
 * Чист JavaScript без библиотеки: всяка страница вика REST API-то (/api/...) и рисува резултата.
 */
'use strict';

// ------------------------------------------------------------------ API клиент

/** Стойността на CSRF бисквитката, която Spring Security задава. */
function csrfToken() {
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return match ? decodeURIComponent(match[1]) : '';
}

class ApiError extends Error {
  constructor(status, detail, errors) {
    super(detail || 'Грешка ' + status);
    this.status = status;
    this.errors = errors || {};
  }
}

async function api(method, url, body, isForm) {
  const headers = { Accept: 'application/json' };
  if (method !== 'GET') {
    // След изход Spring Security изтрива CSRF бисквитката – всяка GET заявка задава нова.
    if (!csrfToken()) await fetch('/api/auth/me', { credentials: 'same-origin' });
    headers['X-XSRF-TOKEN'] = csrfToken();
  }
  let payload;
  if (body !== undefined) {
    if (isForm) {
      headers['Content-Type'] = 'application/x-www-form-urlencoded';
      payload = new URLSearchParams(body);
    } else {
      headers['Content-Type'] = 'application/json';
      payload = JSON.stringify(body);
    }
  }
  const response = await fetch(url, { method, headers, body: payload, credentials: 'same-origin' });
  if (response.status === 204) return null;
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    if (response.status === 401 && state.me && !url.startsWith('/api/auth/login')) {
      state.me = null;
      showAuth('Сесията е изтекла. Влезте отново.');
    }
    throw new ApiError(response.status, data && data.detail, data && data.errors);
  }
  return data;
}

const get = (url) => api('GET', url);
const post = (url, body) => api('POST', url, body === undefined ? {} : body);
const put = (url, body) => api('PUT', url, body);

// ------------------------------------------------------------------ помощни функции

const $ = (selector, root = document) => root.querySelector(selector);

function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

function query(params) {
  const q = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '' && v !== false) q.set(k, v);
  });
  const s = q.toString();
  return s ? '?' + s : '';
}

const fmtDate = (d) => (d ? new Date(d).toLocaleDateString('bg-BG') : '—');
const fmtDateTime = (d) => (d ? new Date(d).toLocaleString('bg-BG', { dateStyle: 'short', timeStyle: 'short' }) : '—');

const LABELS = {
  ADMIN: 'Администратор', OPERATOR: 'Оператор', READER: 'Читател',
  AVAILABLE: 'В основния фонд', ARCHIVED: 'Архив (само читалня)', DISCARDED: 'Бракуван',
  GOOD: 'Добро', WORN: 'Износено', DAMAGED: 'Повредено',
  HOME: 'Вкъщи', READING_ROOM: 'Читалня',
  PENDING: 'Чакащо', APPROVED: 'Одобрено', REJECTED: 'Отказано',
  NEW_REGISTRATION: 'Ново заявление', OVERDUE_LOAN: 'Просрочие', ARCHIVE_RECOMMENDED: 'За архив'
};
const label = (v) => LABELS[v] || v;

function pill(text, kind = '') {
  return `<span class="pill ${kind}">${esc(text)}</span>`;
}

function table(columns, rows, emptyText = 'Няма записи.') {
  if (!rows.length) return `<p class="empty">${esc(emptyText)}</p>`;
  const head = columns.map((c) => `<th>${esc(c.title)}</th>`).join('');
  const body = rows.map((row) =>
    '<tr>' + columns.map((c) => `<td class="${c.cls || ''}">${c.render ? c.render(row) : esc(row[c.key])}</td>`).join('') + '</tr>'
  ).join('');
  return `<div class="table-wrap"><table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`;
}

function toast(message, kind = 'success') {
  const el = $('#toast');
  el.textContent = message;
  el.className = 'toast ' + kind;
  el.hidden = false;
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => { el.hidden = true; }, 4500);
}

function errorText(error) {
  const fields = Object.entries(error.errors || {}).map(([f, m]) => `${f}: ${m}`);
  return fields.length ? `${error.message} (${fields.join('; ')})` : error.message;
}

/** Изпълнява действие и показва грешката като съобщение. */
async function attempt(action, successMessage) {
  try {
    const result = await action();
    if (successMessage) toast(successMessage, 'success');
    return result;
  } catch (e) {
    toast(errorText(e), 'error');
    throw e;
  }
}

function formData(form) {
  const data = {};
  new FormData(form).forEach((value, key) => {
    data[key] = typeof value === 'string' ? value.trim() : value;
  });
  return data;
}

/** Модален прозорец с формуляр. onSubmit връща true, за да се затвори. */
function openDialog(title, innerHtml, onSubmit, submitText = 'Запази') {
  const dialog = $('#dialog');
  $('#dialog-body').innerHTML = `
    <form class="form" method="dialog">
      <h3>${esc(title)}</h3>
      ${innerHtml}
      <div class="dialog-actions">
        <button type="button" class="btn" data-close>Отказ</button>
        ${onSubmit ? `<button type="submit" class="btn primary">${esc(submitText)}</button>` : ''}
      </div>
    </form>`;
  const form = $('form', dialog);
  $('[data-close]', dialog).onclick = () => dialog.close();
  form.onsubmit = async (event) => {
    event.preventDefault();
    if (!onSubmit) return dialog.close();
    try {
      if (await onSubmit(formData(form))) dialog.close();
    } catch (e) { /* грешката е показана */ }
  };
  dialog.showModal();
}

// ------------------------------------------------------------------ състояние и навигация

const state = { me: null, page: null, genres: [] };

const isStaff = () => state.me && (state.me.role === 'ADMIN' || state.me.role === 'OPERATOR');
const isAdmin = () => state.me && state.me.role === 'ADMIN';

function pagesForRole() {
  if (isStaff()) {
    return [
      ['dashboard', 'Табло'],
      ['catalog', 'Каталог'],
      ['loans', 'Заемания'],
      ['users', 'Потребители'],
      ['registrations', 'Формуляри'],
      ['reports', 'Справки'],
      ['ai', 'AI препоръки'],
      ['notifications', 'Известия'],
      ['audit', 'Одит']
    ];
  }
  return [
    ['catalog', 'Каталог'],
    ['loans', 'Моите заемания'],
    ['ai', 'AI препоръки'],
    ['notifications', 'Известия'],
    ['profile', 'Моят профил']
  ];
}

function renderNav() {
  $('#nav').innerHTML = pagesForRole()
    .map(([id, title]) => `<button data-page="${id}" class="${state.page === id ? 'active' : ''}">${esc(title)}</button>`)
    .join('');
  $('#nav').querySelectorAll('button').forEach((b) => { b.onclick = () => go(b.dataset.page); });
}

async function go(page) {
  state.page = page;
  renderNav();
  const view = $('#view');
  view.innerHTML = '<p class="empty">Зареждане…</p>';
  try {
    await PAGES[page](view);
  } catch (e) {
    view.innerHTML = `<div class="message error">${esc(errorText(e))}</div>`;
  }
  refreshBell();
}

async function refreshBell() {
  if (!state.me) return;
  try {
    const list = await get('/api/notifications');
    const unseen = list.filter((n) => !n.seen).length;
    $('#bell-count').textContent = unseen;
    $('#bell-count').hidden = unseen === 0;
  } catch (e) { /* без значение */ }
}

// ------------------------------------------------------------------ страници

const PAGES = {};

/* ---------- Табло ---------- */
PAGES.dashboard = async (view) => {
  const [inv, overdue, archive, pending] = await Promise.all([
    get('/api/reports/inventory'),
    get('/api/reports/overdue'),
    get('/api/reports/archive-candidates'),
    get('/api/registrations?status=PENDING')
  ]);
  const stat = (value, text) => `<div class="stat"><div class="value">${value}</div><div class="label">${esc(text)}</div></div>`;
  view.innerHTML = `
    <h2>Табло</h2>
    <div class="stats">
      ${stat(inv.books, 'заглавия')}
      ${stat(inv.copies, 'екземпляра')}
      ${stat(inv.available, 'свободни')}
      ${stat(inv.onLoan, 'заети')}
      ${stat(inv.archived, 'в архив')}
      ${stat(inv.damaged, 'повредени')}
      ${stat(inv.discarded, 'бракувани')}
    </div>
    <div class="grid-2">
      <div class="card"><h3>Просрочени книги</h3>${table([
        { title: 'Читател', key: 'readerName' },
        { title: 'Книга', render: (r) => `${esc(r.bookTitle)}<br><small>${esc(r.inventoryNumber)}</small>` },
        { title: 'Срок', render: (r) => fmtDate(r.dueDate) },
        { title: 'Дни', render: (r) => pill(r.daysOverdue, 'danger') }
      ], overdue, 'Няма просрочени книги.')}</div>
      <div class="card"><h3>Чакащи заявления</h3>${table([
        { title: 'Име', key: 'fullName' },
        { title: 'Имейл', key: 'email' },
        { title: 'Подадено', render: (r) => fmtDateTime(r.submittedAt) }
      ], pending, 'Няма чакащи заявления.')}</div>
      <div class="card"><h3>Стари издания за архивиране</h3>${table([
        { title: 'Инв. №', key: 'inventoryNumber' },
        { title: 'Книга', key: 'bookTitle' },
        { title: 'Издание', key: 'publicationYear' }
      ], archive, 'Няма книги за архивиране.')}</div>
    </div>`;
};

/* ---------- Каталог ---------- */
PAGES.catalog = async (view) => {
  state.genres = await get('/api/books/genres');
  view.innerHTML = `
    <h2>Каталог</h2>
    <div class="toolbar">
      <input id="f-query" placeholder="Заглавие, автор или инв. №">
      <select id="f-genre"><option value="">Всички жанрове</option>${state.genres.map((g) => `<option>${esc(g)}</option>`).join('')}</select>
      ${isStaff() ? `<select id="f-state"><option value="">Всякакво състояние</option>
          <option value="AVAILABLE">${label('AVAILABLE')}</option>
          <option value="ARCHIVED">${label('ARCHIVED')}</option>
          <option value="DISCARDED">${label('DISCARDED')}</option></select>` : ''}
      <button class="btn" id="f-search">Търси</button>
      <span class="spacer"></span>
      ${isStaff() ? '<button class="btn primary" id="add-book">+ Нова книга</button>' : ''}
    </div>
    <div class="card" id="catalog-list"></div>`;

  const load = async () => {
    const books = await get('/api/books' + query({
      query: $('#f-query').value.trim(),
      genre: $('#f-genre').value,
      state: $('#f-state') ? $('#f-state').value : ''
    }));
    renderBooks(books);
  };
  $('#f-search').onclick = load;
  $('#f-query').onkeydown = (e) => { if (e.key === 'Enter') load(); };
  $('#f-genre').onchange = load;
  if ($('#f-state')) $('#f-state').onchange = load;
  if ($('#add-book')) $('#add-book').onclick = () => addBookDialog(load);
  PAGES.catalog.reload = load;
  await load();
};

function copyBadges(copy) {
  const parts = [];
  if (copy.onLoan) parts.push(pill('Зает', 'warn'));
  if (copy.state === 'ARCHIVED') parts.push(pill('Архив', 'info'));
  if (copy.state === 'DISCARDED') parts.push(pill('Бракуван', 'danger'));
  if (copy.condition !== 'GOOD') parts.push(pill(label(copy.condition), copy.condition === 'DAMAGED' ? 'danger' : 'warn'));
  if (!parts.length) parts.push(pill('Свободен', 'ok'));
  return parts.join('');
}

function renderBooks(books) {
  const columns = [
    { title: 'Книга', render: (b) => `<strong>${esc(b.title)}</strong><br><small>${esc(b.author)} · ${b.publicationYear}</small>` },
    { title: 'Жанр', key: 'genre' },
    { title: 'Свободни', render: (b) => pill(`${b.availableCopies} / ${b.totalCopies}`, b.availableCopies ? 'ok' : 'warn') },
    {
      title: 'Екземпляри',
      render: (b) => b.copies.map((c) => `<div>${esc(c.inventoryNumber)} ${copyBadges(c)}
        ${isStaff() && c.state !== 'DISCARDED' ? `<button class="btn small" data-copy="${c.id}" data-book="${b.id}">⋯</button>` : ''}</div>`).join('')
    }
  ];
  if (isStaff()) {
    columns.push({ title: '', cls: 'actions', render: (b) => `<button class="btn small" data-add-copy="${b.id}">+ екземпляр</button>` });
  }
  const box = $('#catalog-list');
  box.innerHTML = table(columns, books, 'Няма книги по зададените критерии.');
  const byId = Object.fromEntries(books.map((b) => [b.id, b]));
  box.querySelectorAll('[data-add-copy]').forEach((btn) => {
    btn.onclick = () => openDialog('Нов екземпляр', '<label>Инвентарен номер <input name="inventoryNumber" required></label>',
      async (d) => {
        await attempt(() => post(`/api/books/${btn.dataset.addCopy}/copies`, d), 'Екземплярът е добавен.');
        PAGES.catalog.reload();
        return true;
      });
  });
  box.querySelectorAll('[data-copy]').forEach((btn) => {
    const book = byId[btn.dataset.book];
    const copy = book.copies.find((c) => String(c.id) === btn.dataset.copy);
    btn.onclick = () => copyActionsDialog(book, copy);
  });
}

function copyActionsDialog(book, copy) {
  openDialog(`Екземпляр ${copy.inventoryNumber} – ${book.title}`, `
    <p>Състояние: ${label(copy.state)} · ${label(copy.condition)} ${copy.onLoan ? '· зает' : ''}</p>
    <label>Физическо състояние
      <select name="condition">${['GOOD', 'WORN', 'DAMAGED'].map((c) =>
        `<option value="${c}" ${c === copy.condition ? 'selected' : ''}>${label(c)}</option>`).join('')}</select>
    </label>
    <div class="toolbar">
      <button type="button" class="btn" id="act-archive" ${copy.state !== 'AVAILABLE' ? 'disabled' : ''}>Архивирай</button>
      <button type="button" class="btn danger" id="act-discard" ${copy.condition !== 'DAMAGED' ? 'disabled' : ''}>Бракувай</button>
    </div>
    <p class="hint">Архивираните книги се ползват само в читалня. Бракуват се само повредени екземпляри – окончателно.</p>`,
    async (d) => {
      await attempt(() => put(`/api/copies/${copy.id}/condition`, { condition: d.condition }), 'Състоянието е записано.');
      PAGES.catalog.reload();
      return true;
    }, 'Запази състоянието');
  $('#act-archive').onclick = async () => {
    await attempt(() => post(`/api/copies/${copy.id}/archive`), 'Екземплярът е архивиран.');
    $('#dialog').close();
    PAGES.catalog.reload();
  };
  $('#act-discard').onclick = async () => {
    if (!confirm('Бракуването е окончателно. Продължаване?')) return;
    await attempt(() => post(`/api/copies/${copy.id}/discard`), 'Екземплярът е бракуван.');
    $('#dialog').close();
    PAGES.catalog.reload();
  };
}

function addBookDialog(reload) {
  openDialog('Нова книга', `
    <div class="form-row">
      <label>Инвентарен номер <input name="inventoryNumber" required placeholder="INV-0100"></label>
      <label>Година на издание <input name="publicationYear" type="number" min="1450" required></label>
    </div>
    <label>Заглавие <input name="title" required></label>
    <label>Автор <input name="author" required></label>
    <label>Жанр <input name="genre" required list="genre-list">
      <datalist id="genre-list">${state.genres.map((g) => `<option>${esc(g)}</option>`).join('')}</datalist></label>
    <label>Описание (ползва се и от AI модела) <textarea name="description" rows="3"></textarea></label>`,
    async (d) => {
      d.publicationYear = d.publicationYear ? Number(d.publicationYear) : null;
      await attempt(() => post('/api/books', d), 'Книгата е добавена.');
      reload();
      return true;
    });
}

/* ---------- Заемания ---------- */
PAGES.loans = async (view) => {
  const staff = isStaff();
  view.innerHTML = `
    <h2>${staff ? 'Заемания' : 'Моите заемания'}</h2>
    ${staff ? `<div class="card"><h3>Отдаване на книга</h3>
      <form id="borrow-form" class="form-row">
        <label>Инвентарен номер <input name="inventoryNumber" required placeholder="INV-0001"></label>
        <label>Читател <select name="readerId" id="reader-select" required></select></label>
        <label>Начин <select name="mode"><option value="HOME">Вкъщи (14 дни)</option><option value="READING_ROOM">Читалня (до края на деня)</option></select></label>
        <button class="btn primary" type="submit">Отдай</button>
      </form></div>` : ''}
    <div class="toolbar">
      <label><input type="checkbox" id="f-active"> само невърнати</label>
      <label><input type="checkbox" id="f-overdue"> само просрочени</label>
    </div>
    <div class="card" id="loan-list"></div>`;

  if (staff) {
    const readers = await get('/api/accounts?role=READER&active=true');
    $('#reader-select').innerHTML = readers.map((r) => `<option value="${r.id}">${esc(r.fullName)} (${esc(r.email)})</option>`).join('');
    $('#borrow-form').onsubmit = async (e) => {
      e.preventDefault();
      const d = formData(e.target);
      d.readerId = Number(d.readerId);
      try {
        await attempt(() => post('/api/loans', d), 'Книгата е отдадена.');
        e.target.inventoryNumber.value = '';
        load();
      } catch (err) { /* показано */ }
    };
  }

  const load = async () => {
    const loans = await get('/api/loans' + query({
      activeOnly: $('#f-active').checked,
      overdueOnly: $('#f-overdue').checked
    }));
    const columns = [
      { title: 'Книга', render: (l) => `${esc(l.bookTitle)}<br><small>${esc(l.inventoryNumber)}</small>` }
    ];
    if (staff) columns.push({ title: 'Читател', key: 'readerName' });
    columns.push(
      { title: 'Начин', render: (l) => pill(label(l.mode), l.mode === 'HOME' ? 'info' : '') },
      { title: 'Взета', render: (l) => fmtDate(l.borrowedAt) },
      { title: 'Срок', render: (l) => fmtDate(l.dueDate) + (l.overdue ? ' ' + pill('просрочена', 'danger') : '') },
      { title: 'Върната', render: (l) => (l.returnedAt ? fmtDate(l.returnedAt) + ' · ' + label(l.returnCondition) : pill('у читателя', 'warn')) }
    );
    if (staff) {
      columns.push({ title: '', cls: 'actions', render: (l) => (l.returnedAt ? '' : `<button class="btn small" data-return="${l.id}">Върни</button>`) });
    }
    $('#loan-list').innerHTML = table(columns, loans, 'Няма заемания.');
    $('#loan-list').querySelectorAll('[data-return]').forEach((btn) => {
      btn.onclick = () => openDialog('Връщане на книга', `
        <label>Състояние на книгата при връщане
          <select name="condition"><option value="GOOD">Добро</option><option value="WORN">Износено</option><option value="DAMAGED">Повредено</option></select>
        </label>`, async (d) => {
        await attempt(() => post(`/api/loans/${btn.dataset.return}/return`, d), 'Книгата е върната.');
        load();
        return true;
      }, 'Приеми');
    });
  };
  $('#f-active').onchange = load;
  $('#f-overdue').onchange = load;
  await load();
};

/* ---------- Потребители ---------- */
PAGES.users = async (view) => {
  view.innerHTML = `
    <h2>Потребители</h2>
    <div class="toolbar">
      <input id="u-query" placeholder="Име или имейл">
      <select id="u-role"><option value="">Всички роли</option><option value="READER">Читатели</option><option value="OPERATOR">Оператори</option><option value="ADMIN">Администратори</option></select>
      <select id="u-active"><option value="">Активни и отписани</option><option value="true">Само активни</option><option value="false">Само отписани</option></select>
      <button class="btn" id="u-search">Търси</button>
      <span class="spacer"></span>
      <button class="btn primary" id="add-reader">+ Читател</button>
      ${isAdmin() ? '<button class="btn primary" id="add-operator">+ Оператор</button>' : ''}
    </div>
    <div class="card" id="user-list"></div>`;

  const load = async () => {
    const users = await get('/api/accounts' + query({
      query: $('#u-query').value.trim(), role: $('#u-role').value, active: $('#u-active').value
    }));
    $('#user-list').innerHTML = table([
      { title: 'Име', render: (u) => `<a href="#" data-details="${u.id}">${esc(u.fullName)}</a>` },
      { title: 'Имейл', key: 'email' },
      { title: 'Роля', render: (u) => label(u.role) },
      { title: 'Одобрен на', render: (u) => fmtDate(u.approvedAt) },
      { title: 'Статус', render: (u) => (u.active ? pill('активен', 'ok') : pill('отписан', 'danger')) },
      { title: '', cls: 'actions', render: (u) => (u.role === 'READER' && u.active ? `<button class="btn small danger" data-deactivate="${u.id}">Отпиши</button>` : '') }
    ], users);
    $('#user-list').querySelectorAll('[data-details]').forEach((a) => {
      a.onclick = (e) => { e.preventDefault(); userDetails(a.dataset.details); };
    });
    $('#user-list').querySelectorAll('[data-deactivate]').forEach((btn) => {
      btn.onclick = async () => {
        if (!confirm('Да бъде ли отписан читателят?')) return;
        await attempt(() => post(`/api/accounts/readers/${btn.dataset.deactivate}/deactivate`), 'Читателят е отписан.');
        load();
      };
    });
  };
  const accountForm = `
    <label>Име и фамилия <input name="fullName" required></label>
    <label>Имейл <input name="email" type="email" required></label>
    <label>Начална парола <input name="password" type="text" minlength="10" required></label>
    <p class="hint">Поне 10 символа, с буква и цифра. Предайте паролата лично.</p>`;
  $('#add-reader').onclick = () => openDialog('Нов читател', accountForm, async (d) => {
    await attempt(() => post('/api/accounts/readers', d), 'Читателят е създаден.');
    load();
    return true;
  });
  if ($('#add-operator')) {
    $('#add-operator').onclick = () => openDialog('Нов оператор', accountForm, async (d) => {
      await attempt(() => post('/api/accounts/operators', d), 'Операторът е създаден.');
      load();
      return true;
    });
  }
  $('#u-search').onclick = load;
  $('#u-query').onkeydown = (e) => { if (e.key === 'Enter') load(); };
  $('#u-role').onchange = load;
  $('#u-active').onchange = load;
  await load();
};

async function userDetails(id) {
  const d = await attempt(() => get(`/api/accounts/${id}`));
  openDialog(`${d.account.fullName} – ${label(d.account.role)}`, `
    <p>${esc(d.account.email)} · одобрен на ${fmtDate(d.account.approvedAt)} ·
      ${d.account.active ? pill('активен', 'ok') : pill('отписан', 'danger')}</p>
    <p>Заемания: ${d.loans.length} · у читателя: ${d.activeLoans} · закъснели: ${d.lateLoans}</p>
    ${table([
      { title: 'Книга', key: 'bookTitle' },
      { title: 'Начин', render: (l) => label(l.mode) },
      { title: 'Взета', render: (l) => fmtDate(l.borrowedAt) },
      { title: 'Върната', render: (l) => (l.returnedAt ? fmtDate(l.returnedAt) : pill('у читателя', 'warn')) }
    ], d.loans, 'Няма заемания.')}`, null);
}

/* ---------- Моят профил (читател) ---------- */
PAGES.profile = async (view) => {
  const d = await get(`/api/accounts/${state.me.id}`);
  view.innerHTML = `
    <h2>Моят профил</h2>
    <div class="card">
      <p><strong>${esc(d.account.fullName)}</strong> · ${esc(d.account.email)}</p>
      <p>Читател от ${fmtDate(d.account.approvedAt)} · заемания: ${d.loans.length} · в момента у мен: ${d.activeLoans} · закъснели: ${d.lateLoans}</p>
    </div>`;
};

/* ---------- Формуляри ---------- */
PAGES.registrations = async (view) => {
  view.innerHTML = `
    <h2>Подадени формуляри</h2>
    <div class="toolbar">
      <select id="r-status"><option value="">Всички</option><option value="PENDING" selected>Чакащи</option><option value="APPROVED">Одобрени</option><option value="REJECTED">Отказани</option></select>
    </div>
    <div class="card" id="reg-list"></div>`;
  const load = async () => {
    const list = await get('/api/registrations' + query({ status: $('#r-status').value }));
    $('#reg-list').innerHTML = table([
      { title: 'Подадено', render: (r) => fmtDateTime(r.submittedAt) },
      { title: 'Заявител', render: (r) => `${esc(r.fullName)}<br><small>${esc(r.email)} ${esc(r.phone || '')}</small>` },
      { title: 'Съобщение', render: (r) => esc(r.message || '—') },
      { title: 'Статус', render: (r) => pill(label(r.status), r.status === 'APPROVED' ? 'ok' : r.status === 'REJECTED' ? 'danger' : 'warn') +
          (r.reviewerName ? `<br><small>${esc(r.reviewerName)}, ${fmtDateTime(r.reviewedAt)}</small>` : '') +
          (r.rejectionReason ? `<br><small>${esc(r.rejectionReason)}</small>` : '') },
      { title: '', cls: 'actions', render: (r) => (r.status === 'PENDING'
          ? `<button class="btn small primary" data-approve="${r.id}">Одобри</button> <button class="btn small danger" data-reject="${r.id}">Откажи</button>` : '') }
    ], list);
    $('#reg-list').querySelectorAll('[data-approve]').forEach((btn) => {
      btn.onclick = () => openDialog('Одобрение на заявление', `
        <label>Начална парола за читателя <input name="initialPassword" minlength="10" required></label>
        <p class="hint">Създава се читателски профил. Предайте паролата лично на читателя.</p>`, async (d) => {
        await attempt(() => post(`/api/registrations/${btn.dataset.approve}/approve`, d), 'Профилът е създаден.');
        load();
        return true;
      }, 'Одобри');
    });
    $('#reg-list').querySelectorAll('[data-reject]').forEach((btn) => {
      btn.onclick = () => openDialog('Отказ', '<label>Причина <textarea name="reason" required rows="3"></textarea></label>', async (d) => {
        await attempt(() => post(`/api/registrations/${btn.dataset.reject}/reject`, d), 'Заявлението е отказано.');
        load();
        return true;
      }, 'Откажи');
    });
  };
  $('#r-status').onchange = load;
  await load();
};

/* ---------- Справки ---------- */
PAGES.reports = async (view) => {
  const [ratings, overdue, archive] = await Promise.all([
    get('/api/reports/reader-ratings'),
    get('/api/reports/overdue'),
    get('/api/reports/archive-candidates')
  ]);
  view.innerHTML = `
    <h2>Справки</h2>
    <div class="card"><h3>Рейтинг на читателите</h3>
      <p class="hint">100 точки минус 20 за всяко закъсняло връщане. Лоялен е читател с поне 60 точки. (SQL изглед vw_reader_rating)</p>
      ${table([
        { title: 'Читател', render: (r) => `${esc(r.fullName)}<br><small>${esc(r.email)}</small>` },
        { title: 'Заемания', key: 'totalLoans' },
        { title: 'Закъснели', key: 'lateLoans' },
        { title: 'У читателя', key: 'activeLoans' },
        { title: 'Точки', key: 'score' },
        { title: 'Оценка', render: (r) => (r.loyal ? pill('лоялен', 'ok') : pill('нелоялен', 'danger')) }
      ], ratings)}
    </div>
    <div class="grid-2">
      <div class="card"><h3>Просрочени (процедура sp_overdue_loans)</h3>${table([
        { title: 'Читател', key: 'readerName' },
        { title: 'Книга', key: 'bookTitle' },
        { title: 'Инв. №', key: 'inventoryNumber' },
        { title: 'Дни', key: 'daysOverdue' }
      ], overdue, 'Няма просрочени книги.')}</div>
      <div class="card"><h3>За архивиране (процедура sp_archive_candidates)</h3>${table([
        { title: 'Инв. №', key: 'inventoryNumber' },
        { title: 'Книга', key: 'bookTitle' },
        { title: 'Издание', key: 'publicationYear' }
      ], archive, 'Няма книги за архивиране.')}</div>
    </div>`;
};

/* ---------- AI препоръки ---------- */
PAGES.ai = async (view) => {
  const model = await get('/api/recommendations/model');
  view.innerHTML = `
    <h2>AI препоръки</h2>
    <div class="card">
      <form id="reco-form" class="toolbar">
        <input name="query" style="flex:1" placeholder="Опишете какво ви интересува, напр. „магия и дракони“ или „космос и роботи“">
        <button class="btn primary" type="submit">Препоръчай</button>
      </form>
      <p class="hint">Оставете полето празно, за да получите препоръки според досегашните си заемания.</p>
      <div id="reco-result"></div>
    </div>
    <div class="card"><h3>Модел</h3>
      <p>${esc(model.algorithm)} · обучен ${fmtDateTime(model.trainedAt)}</p>
      <p>Примери: ${model.trainingExamples} за обучение + ${model.testExamples} отделени за тест · речник: ${model.vocabularySize} думи-основи</p>
      <p>Оценка върху тестовия дял: <strong>accuracy ${(model.accuracy * 100).toFixed(1)}%</strong> · macro F1 ${(model.macroF1 * 100).toFixed(1)}%</p>
      <p>Жанрове: ${model.genres.map((g) => pill(g, 'info')).join(' ')}</p>
      ${isStaff() ? '<button class="btn" id="retrain">Преобучи с текущия каталог</button>' : ''}
    </div>`;
  const run = async (q) => {
    const r = await attempt(() => get('/api/recommendations' + query({ query: q })));
    const basis = { QUERY: 'по въведените интереси', HISTORY: 'по историята на заеманията', STARTER: 'начална селекция' }[r.basedOn];
    let html = `<p>Основа: <strong>${basis}</strong>`;
    if (r.predictedGenre) html += ` · предвиден жанр ${pill(r.predictedGenre, 'info')} (${Math.round(r.confidence * 100)}% увереност)`;
    if (r.recognizedWords.length) html += ` · разпознати думи: ${r.recognizedWords.map(esc).join(', ')}`;
    html += '</p>';
    if (!r.items.length) {
      html += `<p class="empty">${r.predictedGenre ? 'Няма свободни непрочетени книги от този жанр.' : 'Моделът не разпозна думи от текста – опитайте с други.'}</p>`;
    } else {
      html += '<div class="reco">' + r.items.map((i) => `
        <div class="item">
          <div class="title">${esc(i.title)}</div>
          <div class="meta">${esc(i.author)} · ${esc(i.genre)}</div>
          ${r.basedOn !== 'STARTER' ? `<div class="meter" title="колко типична е за жанра"><span style="width:${Math.round(i.score * 100)}%"></span></div>` : ''}
        </div>`).join('') + '</div>';
    }
    $('#reco-result').innerHTML = html;
  };
  $('#reco-form').onsubmit = (e) => { e.preventDefault(); run(e.target.query.value.trim()).catch(() => {}); };
  if ($('#retrain')) {
    $('#retrain').onclick = async () => {
      await attempt(() => post('/api/recommendations/model/retrain'), 'Моделът е преобучен.');
      go('ai');
    };
  }
  await run('').catch(() => {});
};

/* ---------- Известия ---------- */
PAGES.notifications = async (view) => {
  const list = await get('/api/notifications');
  view.innerHTML = `
    <h2>Известия</h2>
    ${isStaff() ? '<div class="toolbar"><button class="btn" id="scan">Провери за нови събития</button><span class="hint">Проверката се прави автоматично всяка минута.</span></div>' : ''}
    <div class="card">${list.length ? list.map((n) => `
      <div class="notice ${n.seen ? '' : 'unseen'}">
        <div>${pill(label(n.type), n.type === 'OVERDUE_LOAN' ? 'danger' : n.type === 'ARCHIVE_RECOMMENDED' ? 'warn' : 'info')}</div>
        <div class="text">${esc(n.message)}<div class="time">${fmtDateTime(n.createdAt)}</div></div>
        ${n.seen ? '' : `<button class="btn small" data-seen="${n.id}">Прочетено</button>`}
      </div>`).join('') : '<p class="empty">Нямате известия.</p>'}</div>`;
  view.querySelectorAll('[data-seen]').forEach((btn) => {
    btn.onclick = async () => {
      await attempt(() => post(`/api/notifications/${btn.dataset.seen}/seen`));
      go('notifications');
    };
  });
  if ($('#scan')) {
    $('#scan').onclick = async () => {
      const r = await attempt(() => post('/api/notifications/scan'));
      toast(`Нови известия: ${r.overdueNotifications} за просрочия, ${r.archiveNotifications} за архив.`);
      go('notifications');
    };
  }
};

/* ---------- Одит ---------- */
PAGES.audit = async (view) => {
  const list = await get('/api/reports/audit?limit=200');
  view.innerHTML = `
    <h2>Одит</h2>
    <p class="hint">Всяко действие се записва в таблица audit_events и във файла logs/audit.log (Log4j2).</p>
    <div class="card">${table([
      { title: 'Време', render: (a) => fmtDateTime(a.createdAt) },
      { title: 'Потребител', key: 'actor' },
      { title: 'Действие', render: (a) => pill(a.action, 'info') },
      { title: 'Обект', key: 'target' }
    ], list)}</div>`;
};

// ------------------------------------------------------------------ вход / изход

function showAuth(message) {
  $('#app-screen').hidden = true;
  $('#auth-screen').hidden = false;
  const box = $('#auth-message');
  box.hidden = !message;
  box.className = 'message error';
  box.textContent = message || '';
}

function showApp() {
  $('#auth-screen').hidden = true;
  $('#app-screen').hidden = false;
  $('#me').textContent = `${state.me.fullName} · ${label(state.me.role)}`;
  go(isStaff() ? 'dashboard' : 'catalog');
}

function setupAuth() {
  document.querySelectorAll('[data-auth-tab]').forEach((tab) => {
    tab.onclick = () => {
      document.querySelectorAll('[data-auth-tab]').forEach((t) => t.classList.toggle('active', t === tab));
      $('#login-form').hidden = tab.dataset.authTab !== 'login';
      $('#apply-form').hidden = tab.dataset.authTab !== 'apply';
      $('#auth-message').hidden = true;
    };
  });

  $('#login-form').onsubmit = async (e) => {
    e.preventDefault();
    try {
      await api('POST', '/api/auth/login', formData(e.target), true);
      state.me = await get('/api/auth/me');
      e.target.reset();
      showApp();
    } catch (err) {
      showAuth(err.message);
    }
  };

  $('#apply-form').onsubmit = async (e) => {
    e.preventDefault();
    const box = $('#auth-message');
    try {
      await post('/api/public/registrations', formData(e.target));
      e.target.reset();
      box.className = 'message success';
      box.textContent = 'Заявлението е изпратено. Ще получите паролата си лично от библиотеката.';
    } catch (err) {
      box.className = 'message error';
      box.textContent = errorText(err);
    }
    box.hidden = false;
  };

  $('#logout').onclick = async () => {
    await api('POST', '/api/auth/logout').catch(() => {});
    state.me = null;
    showAuth();
  };
  $('#bell').onclick = () => go('notifications');
}

async function start() {
  setupAuth();
  try {
    state.me = await get('/api/auth/me');
    showApp();
  } catch (e) {
    showAuth();
  }
  setInterval(refreshBell, 60000);
}

start();
