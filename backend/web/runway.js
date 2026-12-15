const $ = (id) => document.getElementById(id);
const LABELS = {
  lean: 'Torso lean', sway: 'Side-to-side sway', stride: 'Ankle separation',
  crossing: 'Centre-line crossing', arm_swing: 'Arm swing',
  counter_rotation: 'Shoulder against pelvis', head_roll: 'Head tilt',
};

function setStatus(message, isError = false) {
  $('status').textContent = message || '';
  $('status').classList.toggle('error', isError);
}

$('analyse').addEventListener('click', async () => {
  const clip = $('clip').files[0];
  if (!clip) { setStatus('Choose a clip first.', true); return; }

  const form = new FormData();
  form.append('file', clip);
  if ($('reference').files[0]) form.append('reference', $('reference').files[0]);

  setStatus('Analysing. This takes a few seconds…');
  $('abstain').hidden = true;
  $('analysis').hidden = true;

  try {
    const response = await fetch('/runway/analyze', { method: 'POST', body: form });
    const body = await response.json();
    if (!response.ok) throw new Error(body.error?.message || `Failed (${response.status})`);

    if (body.status !== 'ok') {
      $('abstain').hidden = false;
      $('abstain').textContent = body.message || 'This clip could not be judged.';
      setStatus('');
      return;
    }
    render(body);
    setStatus(body.mode === 'reference'
      ? `Compared against the reference. ${body.events.length} point(s) of difference.`
      : `No reference given, so this is measured against the rest of your own walk. ${body.events.length} point(s).`);
  } catch (error) {
    setStatus(error.message, true);
  }
});

function render(result) {
  $('analysis').hidden = false;
  $('player').src = result.video_url;

  const list = $('events');
  list.innerHTML = '';
  if (!result.events.length) {
    const item = document.createElement('li');
    item.className = 'event';
    item.textContent = result.mode === 'reference'
      ? 'No difference from the reference above the reporting threshold.'
      : 'Nothing stands out from the rest of this walk.';
    list.appendChild(item);
  }
  for (const event of result.events) {
    const item = document.createElement('li');
    item.className = 'event';
    item.tabIndex = 0;
    const confidence = Math.round(event.confidence * 100);
    item.innerHTML = `
      <span class="time">${event.start.toFixed(1)}s</span>
      <span class="metric">${LABELS[event.metric] || event.metric}</span>
      <span class="direction">${event.direction} by ${event.magnitude}</span>
      <span class="confidence ${confidence < 50 ? 'low' : ''}">${confidence}% confidence</span>`;
    const seek = () => { $('player').currentTime = event.start; $('player').play(); };
    item.addEventListener('click', seek);
    item.addEventListener('keydown', (e) => { if (e.key === 'Enter') seek(); });
    list.appendChild(item);
  }

  const phases = $('phases');
  phases.innerHTML = '';
  for (const phase of result.phases || []) {
    const item = document.createElement('li');
    item.className = 'phase';
    item.textContent = `${phase.name}: ${phase.start.toFixed(1)}s to ${phase.end.toFixed(1)}s`;
    phases.appendChild(item);
  }

  const table = $('summary');
  table.innerHTML = '<tr><th>Measure</th><th>Mean</th><th>Spread</th></tr>';
  for (const [key, value] of Object.entries(result.summary || {})) {
    const row = document.createElement('tr');
    const mean = value
      ? (value.tightest !== undefined ? `${value.mean} (tightest ${value.tightest})` : value.mean)
      : '—';
    row.innerHTML = `<td>${LABELS[key] || key}</td><td>${mean}</td><td>${value ? value.spread : '—'}</td>`;
    table.appendChild(row);
  }
}
