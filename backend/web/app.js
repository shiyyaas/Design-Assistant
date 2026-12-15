const ORDER = ['shoulder_left', 'shoulder_right', 'waist_left', 'waist_right', 'hem_left', 'hem_right'];
const state = { garments: [], filter: 'all', editing: null, anchors: null };
const $ = (id) => document.getElementById(id);

function setStatus(message, isError = false) {
  const el = $('status');
  el.textContent = message || '';
  el.classList.toggle('error', Boolean(isError));
}

async function api(path, options) {
  const response = await fetch(path, options);
  if (response.status === 204) return null;
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(body.error?.message || `Request failed (${response.status})`);
  }
  return body;
}

async function load() {
  const params = new URLSearchParams();
  if (state.filter === 'needs') params.set('needs_anchors', 'true');
  else if (state.filter !== 'all') params.set('category', state.filter);
  try {
    state.garments = await api(`/garments?${params}`);
    render();
  } catch (error) {
    setStatus(error.message, true);
  }
}

function render() {
  const grid = $('grid');
  grid.innerHTML = '';
  if (!state.garments.length) {
    const empty = document.createElement('p');
    empty.className = 'empty';
    empty.textContent = state.filter === 'all'
      ? 'No garments yet. Add a photograph to begin.'
      : 'Nothing matches that filter.';
    grid.appendChild(empty);
    return;
  }
  for (const garment of state.garments) {
    const card = document.createElement('button');
    card.type = 'button';
    card.className = 'card';
    card.innerHTML = `
      <img src="${garment.texture_path}" alt="">
      <div class="meta">
        <div class="name">${garment.category}</div>
        <div class="sub">${garment.anchors_verified ? 'Anchors set' : 'Needs anchors'}</div>
      </div>`;
    card.addEventListener('click', () => openEditor(garment));
    grid.appendChild(card);
  }
}

$('filters').addEventListener('click', (event) => {
  const chip = event.target.closest('.chip');
  if (!chip) return;
  state.filter = chip.dataset.filter;
  for (const other of document.querySelectorAll('.chip')) {
    other.classList.toggle('active', other === chip);
  }
  load();
});

$('file').addEventListener('change', async (event) => {
  const file = event.target.files[0];
  if (!file) return;
  const form = new FormData();
  form.append('file', file);
  form.append('mode', $('mode').value);
  setStatus('Extracting the garment…');
  try {
    const result = await api('/garments', { method: 'POST', body: form });
    const notes = result.flags.length ? ` Flags: ${result.flags.join(', ')}.` : '';
    const guess = result.suggested_category
      ? ` Suggested category: ${result.suggested_category}.`
      : ' No category suggested.';
    setStatus(`Added.${guess}${notes}`);
    await load();
  } catch (error) {
    setStatus(error.message, true);
  }
  event.target.value = '';
});

function renderHandles() {
  const layer = $('handles');
  layer.innerHTML = '';
  for (const key of ORDER) {
    const point = state.anchors[key];
    const handle = document.createElement('div');
    handle.className = 'handle';
    handle.dataset.key = key;
    handle.tabIndex = 0;
    handle.setAttribute('role', 'slider');
    handle.setAttribute('aria-label', key.replace('_', ' '));
    handle.style.left = `${point.x * 100}%`;
    handle.style.top = `${point.y * 100}%`;
    handle.addEventListener('pointerdown', startDrag);
    handle.addEventListener('keydown', keyMove);
    layer.appendChild(handle);
  }
}

function startDrag(event) {
  event.preventDefault();
  const handle = event.currentTarget;
  handle.setPointerCapture(event.pointerId);
  const move = (moveEvent) => {
    const rect = $('stage-img').getBoundingClientRect();
    const x = Math.min(1, Math.max(0, (moveEvent.clientX - rect.left) / rect.width));
    const y = Math.min(1, Math.max(0, (moveEvent.clientY - rect.top) / rect.height));
    state.anchors[handle.dataset.key] = { x, y };
    handle.style.left = `${x * 100}%`;
    handle.style.top = `${y * 100}%`;
  };
  const stop = () => handle.removeEventListener('pointermove', move);
  handle.addEventListener('pointermove', move);
  handle.addEventListener('pointerup', stop, { once: true });
  handle.addEventListener('pointercancel', stop, { once: true });
}

function keyMove(event) {
  const step = event.shiftKey ? 0.1 : 0.01;
  const deltas = {
    ArrowLeft: [-step, 0], ArrowRight: [step, 0],
    ArrowUp: [0, -step], ArrowDown: [0, step],
  };
  const delta = deltas[event.key];
  if (!delta) return;
  event.preventDefault();
  const key = event.currentTarget.dataset.key;
  const point = state.anchors[key];
  const x = Math.min(1, Math.max(0, point.x + delta[0]));
  const y = Math.min(1, Math.max(0, point.y + delta[1]));
  state.anchors[key] = { x, y };
  event.currentTarget.style.left = `${x * 100}%`;
  event.currentTarget.style.top = `${y * 100}%`;
}

function openEditor(garment) {
  state.editing = garment;
  state.anchors = JSON.parse(JSON.stringify(garment.anchors));
  $('stage-img').src = garment.texture_path;
  $('original-img').src = `/garments/${garment.id}/original`;
  $('sheet-title').textContent = `Garment · ${garment.category}`;
  $('hint').textContent = garment.anchors_verified
    ? 'Anchors are set. Adjust them if the warp looks wrong.'
    : 'Drag the six handles onto the shoulder seam, waist and hem.';
  $('modal').hidden = false;
  renderHandles();
  $('handles').firstElementChild?.focus();
}

function closeEditor() {
  $('modal').hidden = true;
  state.editing = null;
  state.anchors = null;
}

$('close').addEventListener('click', closeEditor);
$('modal').addEventListener('click', (event) => {
  if (event.target === $('modal')) closeEditor();
});
document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && !$('modal').hidden) closeEditor();
});

$('save').addEventListener('click', async () => {
  if (!state.editing) return;
  try {
    await api(`/garments/${state.editing.id}`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ anchors: state.anchors, anchors_verified: true }),
    });
    closeEditor();
    await load();
    setStatus('Anchors saved.');
  } catch (error) {
    setStatus(error.message, true);
  }
});

$('delete').addEventListener('click', async () => {
  if (!state.editing) return;
  if (!confirm('Delete this garment and its cutout?')) return;
  try {
    await api(`/garments/${state.editing.id}`, { method: 'DELETE' });
    closeEditor();
    await load();
    setStatus('Garment deleted.');
  } catch (error) {
    setStatus(error.message, true);
  }
});

load();
