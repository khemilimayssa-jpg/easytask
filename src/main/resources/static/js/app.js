const API = '/api/tasks';
const LABELS = { EN_ATTENTE: 'En attente', EN_COURS: 'En cours', TERMINEE: 'Terminée' };
const CLASSES = { EN_ATTENTE: 'pending', EN_COURS: 'progress', TERMINEE: 'done' };
const $ = (sel) => document.querySelector(sel);
let tasks = [];

const esc = (v) => { const d = document.createElement('div'); d.textContent = v ?? ''; return d.innerHTML; };
const todayIso = () => new Date().toLocaleDateString('sv-SE');
const isLate = (t) => t.status !== 'TERMINEE' && t.dueDate < todayIso();
const fmtDate = (iso) => new Date(iso + 'T00:00:00').toLocaleDateString('fr-FR');

function showToast(message, type = 'success') {
  const toast = $('#toast');
  toast.textContent = message;
  toast.className = 'toast' + (type === 'error' ? ' error' : '');
  toast.hidden = false;
  setTimeout(() => { toast.hidden = true; }, 3000);
}

async function request(url, options) {
  const res = await fetch(url, options);
  if (!res.ok) {
    let msg = 'Erreur serveur';
    try {
      const err = await res.json();
      msg = err.errors ? Object.values(err.errors).join(', ') : (err.message || msg);
    } catch (e) { /* réponse non JSON */ }
    throw new Error(msg);
  }
  return res.status === 204 ? null : res.json();
}

function rowHtml(t) {
  const late = isLate(t) ? '<span class="badge late">En retard</span>' : '';
  return `<tr>
    <td><strong>${esc(t.title)}</strong></td>
    <td class="desc">${esc(t.description)}</td>
    <td>${fmtDate(t.dueDate)}</td>
    <td><span class="badge ${CLASSES[t.status]}">${LABELS[t.status]}</span>${late}</td>
    <td>
      <button class="btn btn-sm" data-action="edit" data-id="${Number(t.id)}">Modifier</button>
      <button class="btn btn-sm btn-danger" data-action="delete" data-id="${Number(t.id)}">Supprimer</button>
    </td>
  </tr>`;
}

function render(stats) {
  $('#statTotal').textContent = stats.total;
  $('#statDone').textContent = stats.terminees;
  $('#statProgress').textContent = stats.enCours;
  $('#statLate').textContent = stats.enRetard;
  const empty = '<tr><td colspan="5" class="empty">Aucune tâche</td></tr>';
  $('#recentBody').innerHTML = tasks.length ? tasks.slice(0, 5).map(rowHtml).join('') : empty;
  $('#allBody').innerHTML = tasks.length ? tasks.map(rowHtml).join('') : empty;
}

async function loadData() {
  try {
    const [list, stats] = await Promise.all([request(API), request(API + '/statistics')]);
    tasks = list;
    render(stats);
  } catch (e) { showToast(e.message, 'error'); }
}

function switchView(name) {
  $('#view-dashboard').hidden = name !== 'dashboard';
  $('#view-tasks').hidden = name !== 'tasks';
  $('#pageTitle').textContent = name === 'dashboard' ? 'Dashboard' : 'Mes tâches';
  document.querySelectorAll('.nav-link').forEach((l) => l.classList.toggle('active', l.dataset.view === name));
  $('#sidebar').classList.remove('open');
}

function openModal(task) {
  $('#taskForm').reset();
  $('#formError').textContent = '';
  $('#taskId').value = task ? task.id : '';
  $('#modalTitle').textContent = task ? 'Modifier la tâche' : 'Ajouter une tâche';
  if (task) {
    $('#title').value = task.title;
    $('#description').value = task.description || '';
    $('#dueDate').value = task.dueDate;
    $('#status').value = task.status;
  } else {
    $('#status').value = 'EN_ATTENTE';
  }
  $('#modal').hidden = false;
  $('#title').focus();
}
const closeModal = () => { $('#modal').hidden = true; };

async function submitForm(e) {
  e.preventDefault();
  const id = $('#taskId').value;
  const payload = {
    title: $('#title').value.trim(),
    description: $('#description').value.trim(),
    dueDate: $('#dueDate').value,
    status: $('#status').value,
  };
  if (!payload.title) { $('#formError').textContent = 'Le titre est obligatoire.'; return; }
  if (!payload.dueDate) { $('#formError').textContent = 'La date limite est obligatoire.'; return; }
  try {
    await request(id ? `${API}/${id}` : API, {
      method: id ? 'PUT' : 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    closeModal();
    showToast(id ? 'Tâche modifiée avec succès' : 'Tâche ajoutée avec succès');
    await loadData();
  } catch (err) { $('#formError').textContent = err.message; }
}

async function handleTableClick(e) {
  const btn = e.target.closest('button[data-action]');
  if (!btn) return;
  const id = Number(btn.dataset.id);
  if (btn.dataset.action === 'edit') {
    openModal(tasks.find((t) => t.id === id));
  } else if (btn.dataset.action === 'delete') {
    if (!confirm('Voulez-vous vraiment supprimer cette tâche ?')) return;
    try {
      await request(`${API}/${id}`, { method: 'DELETE' });
      showToast('Tâche supprimée avec succès');
      await loadData();
    } catch (err) { showToast(err.message, 'error'); }
  }
}

document.addEventListener('DOMContentLoaded', () => {
  $('#currentDate').textContent = new Date().toLocaleDateString('fr-FR',
    { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  document.querySelectorAll('.nav-link').forEach((l) =>
    l.addEventListener('click', (e) => { e.preventDefault(); switchView(l.dataset.view); }));
  document.querySelectorAll('[data-add]').forEach((b) => b.addEventListener('click', () => openModal(null)));
  $('#recentBody').addEventListener('click', handleTableClick);
  $('#allBody').addEventListener('click', handleTableClick);
  $('#taskForm').addEventListener('submit', submitForm);
  $('#cancelBtn').addEventListener('click', closeModal);
  $('#menuBtn').addEventListener('click', () => $('#sidebar').classList.toggle('open'));
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeModal(); });
  loadData();
});
