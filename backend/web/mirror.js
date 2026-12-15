import { solveTPS, buildMesh } from '/tps.js';

const VISION = 'https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14';
const WIDTH = 480;
const HEIGHT = 640;
const MESH_COLUMNS = 10;
const MESH_ROWS = 14;
const SMOOTHING = 0.4;
const MIN_CLOTHES_SHARE = 0.01;

const CLOTHES = 4;
const RESTORE = new Set([1, 2, 3]); // hair, body skin, face skin

const $ = (id) => document.getElementById(id);
const out = $('out');
const ctx = out.getContext('2d');
const video = $('source');

const layers = {
  frame: document.createElement('canvas'),
  clothes: document.createElement('canvas'),
  warped: document.createElement('canvas'),
  restore: document.createElement('canvas'),
};
for (const layer of Object.values(layers)) {
  layer.width = WIDTH;
  layer.height = HEIGHT;
}

let landmarker = null;
let segmenter = null;
let garment = null;
let running = false;
let smoothed = null;
let lastVideoTime = -1;
let frameTimes = [];
let failures = 0;

function setStatus(message, isError = false) {
  $('status').textContent = message || '';
  $('status').classList.toggle('error', isError);
}

function showNotice(message) {
  $('notice').hidden = !message;
  $('notice').textContent = message || '';
}

async function loadGarments() {
  const select = $('garment');
  try {
    const response = await fetch('/garments');
    const garments = await response.json();
    const usable = garments.filter((item) => item.anchors_verified);
    const options = usable.length
      ? usable
      : [await (await fetch('/fixture')).json()];
    for (const item of options) {
      const option = document.createElement('option');
      option.value = item.texture_path;
      option.textContent = `${item.category} · ${item.id.slice(0, 6)}`;
      option.dataset.anchors = JSON.stringify(item.anchors);
      select.appendChild(option);
    }
    selectGarment(options[0]);
    select.addEventListener('change', () => {
      const chosen = options.find((item) => item.texture_path === select.value);
      selectGarment(chosen);
    });
  } catch (error) {
    setStatus(`Could not load garments: ${error.message}`, true);
  }
}

async function selectGarment(item) {
  if (!item) return;
  const image = new Image();
  image.crossOrigin = 'anonymous';
  image.src = item.texture_path;
  await image.decode().catch(() => {});
  garment = { image, anchors: item.anchors };
}

async function initModels() {
  setStatus('Loading models…');
  const { FilesetResolver, PoseLandmarker, ImageSegmenter } = await import(
    `${VISION}/vision_bundle.mjs`
  );
  const fileset = await FilesetResolver.forVisionTasks(`${VISION}/wasm`);
  landmarker = await PoseLandmarker.createFromOptions(fileset, {
    baseOptions: {
      modelAssetPath: 'https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task',
    },
    runningMode: 'VIDEO',
    numPoses: 1,
  });
  segmenter = await ImageSegmenter.createFromOptions(fileset, {
    baseOptions: {
      modelAssetPath: 'https://storage.googleapis.com/mediapipe-models/image_segmenter/selfie_multiclass_256x256/float32/1/selfie_multiclass_256x256.tflite',
    },
    runningMode: 'VIDEO',
    outputCategoryMask: true,
    outputConfidenceMasks: false,
  });
  setStatus('Models ready.');
}

function anchorPoints(landmarks) {
  const at = (index) => {
    const point = landmarks[index];
    return { x: point.x * WIDTH, y: point.y * HEIGHT };
  };
  const shoulderL = at(11);
  const shoulderR = at(12);
  const hipL = at(23);
  const hipR = at(24);
  const drop = (hip, shoulder) => ({
    x: hip.x + (hip.x - shoulder.x) * 0.15,
    y: hip.y + (hip.y - shoulder.y) * 0.6,
  });
  return [
    shoulderL, shoulderR, hipL, hipR,
    drop(hipL, shoulderL), drop(hipR, shoulderR),
  ];
}

function smooth(points) {
  if (!smoothed) {
    smoothed = points.map((point) => ({ ...point }));
    return smoothed;
  }
  smoothed = smoothed.map((previous, index) => ({
    x: previous.x + (points[index].x - previous.x) * SMOOTHING,
    y: previous.y + (points[index].y - previous.y) * SMOOTHING,
  }));
  return smoothed;
}

function texturePoints() {
  const { anchors, image } = garment;
  const order = ['shoulder_left', 'shoulder_right', 'waist_left', 'waist_right', 'hem_left', 'hem_right'];
  return order.map((key) => ({
    x: anchors[key].x * image.naturalWidth,
    y: anchors[key].y * image.naturalHeight,
  }));
}

function drawWarp(person) {
  const texture = texturePoints();
  const params = solveTPS(
    person.map((point) => [point.x, point.y]),
    texture.map((point) => [point.x, point.y]),
  );

  const xs = person.map((p) => p.x);
  const ys = person.map((p) => p.y);
  const bounds = {
    minX: Math.min(...xs) - 20,
    maxX: Math.max(...xs) + 20,
    minY: Math.min(...ys) - 20,
    maxY: Math.max(...ys) + 20,
  };
  const mesh = buildMesh(params, bounds, MESH_COLUMNS, MESH_ROWS);

  const warped = layers.warped.getContext('2d');
  warped.clearRect(0, 0, WIDTH, HEIGHT);
  warped.imageSmoothingEnabled = true;

  for (const [a, b, c] of mesh.triangles) {
    const pa = mesh.vertices[a];
    const pb = mesh.vertices[b];
    const pc = mesh.vertices[c];

    const u0 = pa.tx, v0 = pa.ty, u1 = pb.tx, v1 = pb.ty, u2 = pc.tx, v2 = pc.ty;
    const x0 = pa.x, y0 = pa.y, x1 = pb.x, y1 = pb.y, x2 = pc.x, y2 = pc.y;
    const det = (u1 - u0) * (v2 - v0) - (u2 - u0) * (v1 - v0);
    if (Math.abs(det) < 1e-6) continue;

    const ta = ((x1 - x0) * (v2 - v0) - (x2 - x0) * (v1 - v0)) / det;
    const tb = ((y1 - y0) * (v2 - v0) - (y2 - y0) * (v1 - v0)) / det;
    const tc = ((x2 - x0) * (u1 - u0) - (x1 - x0) * (u2 - u0)) / det;
    const td = ((y2 - y0) * (u1 - u0) - (y1 - y0) * (u2 - u0)) / det;
    const te = x0 - ta * u0 - tc * v0;
    const tf = y0 - tb * u0 - td * v0;

    warped.save();
    warped.beginPath();
    warped.moveTo(x0, y0);
    warped.lineTo(x1, y1);
    warped.lineTo(x2, y2);
    warped.closePath();
    // Stroking widens the clip by a hair so neighbouring triangles do not
    // leave a visible seam along their shared edge.
    warped.lineWidth = 1;
    warped.strokeStyle = '#000';
    warped.stroke();
    warped.clip();
    warped.setTransform(ta, tb, tc, td, te, tf);
    warped.drawImage(garment.image, 0, 0);
    warped.restore();
  }

  warped.globalCompositeOperation = 'destination-in';
  warped.drawImage(layers.clothes, 0, 0);
  warped.globalCompositeOperation = 'source-over';
}

function paintMasks(mask) {
  const data = mask.getAsUint8Array();
  const width = mask.width;
  const height = mask.height;

  const clothesCtx = layers.clothes.getContext('2d');
  const restoreCtx = layers.restore.getContext('2d');
  const clothesImage = clothesCtx.createImageData(width, height);
  const restoreImage = restoreCtx.createImageData(width, height);
  let clothesCount = 0;

  for (let index = 0; index < data.length; index += 1) {
    const value = data[index];
    const offset = index * 4;
    if (value === CLOTHES) {
      clothesImage.data[offset + 3] = 255;
      clothesCount += 1;
    }
    if (RESTORE.has(value)) {
      restoreImage.data[offset + 3] = 255;
    }
  }

  layers.clothes.width = width;
  layers.clothes.height = height;
  layers.warped.width = WIDTH;
  layers.warped.height = HEIGHT;
  clothesCtx.putImageData(clothesImage, 0, 0);
  restoreCtx.putImageData(restoreImage, 0, 0);

  return clothesCount / data.length;
}

function composite(mask) {
  const frame = layers.frame.getContext('2d');
  frame.save();
  frame.translate(WIDTH, 0);
  frame.scale(-1, 1);
  frame.drawImage(video, 0, 0, WIDTH, HEIGHT);
  frame.restore();

  const clothesShare = paintMasks(mask);
  if (clothesShare < MIN_CLOTHES_SHARE) return false;

  drawWarp(smoothed);

  const restore = layers.restore.getContext('2d');
  restore.globalCompositeOperation = 'source-over';
  restore.drawImage(layers.frame, 0, 0);
  restore.globalCompositeOperation = 'destination-in';
  restore.drawImage(layers.clothes, 0, 0, WIDTH, HEIGHT);
  restore.globalCompositeOperation = 'source-over';

  ctx.drawImage(layers.frame, 0, 0);
  ctx.globalCompositeOperation = 'destination-out';
  ctx.drawImage(layers.clothes, 0, 0, WIDTH, HEIGHT);
  ctx.globalCompositeOperation = 'source-over';
  ctx.drawImage(layers.warped, 0, 0);
  ctx.drawImage(layers.restore, 0, 0);
  return true;
}

function loop() {
  if (!running) return;
  const start = performance.now();

  if (video.readyState >= 2 && video.currentTime !== lastVideoTime) {
    lastVideoTime = video.currentTime;
    const stamp = start;

    const poseResult = landmarker.detectForVideo(video, stamp);
    const segmentResult = segmenter.segmentForVideo(video, stamp);
    const mask = segmentResult.categoryMask;

    if (poseResult.landmarks && poseResult.landmarks.length && garment) {
      const points = anchorPoints(poseResult.landmarks[0]);
      smooth(points);
      const painted = composite(mask);
      if (painted) {
        failures = 0;
        showNotice('');
      } else {
        failures += 1;
      }
    } else {
      failures += 1;
    }

    if (failures > 8) {
      showNotice('No person found. Step back so your whole body is in frame.');
      ctx.save();
      ctx.translate(WIDTH, 0);
      ctx.scale(-1, 1);
      ctx.drawImage(video, 0, 0, WIDTH, HEIGHT);
      ctx.restore();
    }
    if (mask && mask.close) mask.close();
    if (segmentResult.close) segmentResult.close();
  }

  const elapsed = performance.now() - start;
  frameTimes.push(elapsed);
  if (frameTimes.length > 60) frameTimes.shift();
  const average = frameTimes.reduce((sum, value) => sum + value, 0) / frameTimes.length;
  const worst = Math.max(...frameTimes);
  $('perf').hidden = false;
  $('perf').textContent = `${(1000 / Math.max(average, 1)).toFixed(0)} fps · ${average.toFixed(1)} ms · worst ${worst.toFixed(0)} ms`;
  $('perf').classList.toggle('bad', worst > 100);

  requestAnimationFrame(loop);
}

async function start() {
  if (running) return;
  try {
    const stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'user', width: { ideal: 720 }, height: { ideal: 960 } },
      audio: false,
    });
    video.srcObject = stream;
    await video.play();
    if (!landmarker) await initModels();
    running = true;
    setStatus('Live. Move slowly for the smoothest result.');
    $('start').disabled = true;
    requestAnimationFrame(loop);
  } catch (error) {
    setStatus(`Camera unavailable: ${error.message}. Serve over HTTPS and allow camera access.`, true);
  }
}

$('start').addEventListener('click', start);
loadGarments();
