import jsQR from 'jsqr';
import { listSightings, recordCleaning, saveSighting } from './store.js';
import './style.css';

const app = document.querySelector('#app');
const asset = (path) => new URL(import.meta.env.BASE_URL + path, location.href).href;
const sample = asset('sample-stinknet.jpg');
const station = { latitude: 33.3062, longitude: -111.8413 };
const stationCode = 'stinknetquest:station:gp-demo-01';
const coordinates = (point) => [point.latitude, point.longitude].map((n) => n.toFixed(5)).join(', ');
const maps = (point) => 'https://www.google.com/maps/search/?api=1&query=' + encodeURIComponent(coordinates(point));
const escape = (str) => String(str).replace(/[&<>"']/g, (c) => ({'&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;'}[c]));
const use = (id, handler) => app.querySelector('#' + id).addEventListener('click', handler);
let draft = {};
let stream;
let frame;
let renderId = 0;
let receipt;
let linkedReport;
const urls = [];
function objectUrl(blob) {
  const url = URL.createObjectURL(blob);
  urls.push(url);
  return url;
}

function stopCamera() {
  stream?.getTracks().forEach((track) => track.stop());
  stream = undefined;
  cancelAnimationFrame(frame);
}

function introduction(title, description) {
  return '<div class="intro"><h1>' + title + '</h1><p>' + description + '</p></div>';
}

function report() {
  app.innerHTML = introduction('Spot stinknet. Protect the trail.', 'Photograph a suspected plant and record where you saw it. Then find a place to brush your boots.') +
    '<div class="columns"><section class="card"><h2>Report a sighting</h2><div class="actions"><button id="camera" class="secondary">Open camera</button><label class="button secondary">Choose photo<input id="photo" type="file" accept="image/*"></label><button id="sample" class="plain">Try a sample photo</button></div>' +
    '<dialog id="camera-modal"><video id="camera-video" playsinline autoplay muted></video><div class="actions"><button id="snap">Take photo</button><button id="close-camera" class="secondary">Close</button></div></dialog>' +
    (draft.photo ? '<img class="preview" alt="Sighting photo preview" src="' + objectUrl(draft.photo) + '">' : '') +
    '<p id="prediction" class="status" role="status"></p><div class="locator"><strong>Sighting location</strong><p id="location" aria-live="polite"></p><div class="actions"><button id="gps" class="secondary">Use my location</button><button id="demo-gps" class="plain">Use demo location</button></div></div>' +
    '<label for="notes">Notes (optional)</label><textarea maxlength="500" id="notes"></textarea><button id="save">Save sighting</button><p id="save-status" role="status"></p></section>' +
    '<aside class="card feature"><img src="' + sample + '" alt="Yellow stinknet flower heads against green foliage"><div><h2>Look for round yellow flower heads</h2><p>Use the photo suggestion to help decide what to report. A ranger can review the sighting later.</p><a class="small" href="https://www.inaturalist.org/observations/57335899" target="_blank" rel="noopener">Sample photo credit · iNaturalist, CC0</a></div></aside></div>';
  const locationStatus = app.querySelector('#location');
  const savedStatus = app.querySelector('#save-status');
  const status = app.querySelector('#prediction');
  const notes = app.querySelector('#notes');
  const save = app.querySelector('#save');
  const photo = app.querySelector('#photo');
  const modal = app.querySelector('#camera-modal');
  const video = app.querySelector('#camera-video');
  status.textContent = draft.suggestion || 'Add a photo to get a model suggestion.';
  locationStatus.textContent = draft.point ? draft.point.source + ' · ' + coordinates(draft.point) : 'Location has not been set.';
  notes.value = draft.notes || '';
  notes.oninput = () => { draft.notes = notes.value; };
  save.disabled = draft.saving || draft.loading;
  const viewDraft = draft;

  async function processPhoto(source, photoType) {
    const request = Symbol();
    viewDraft.request = request;
    viewDraft.loading = true;
    save.disabled = true;
    status.textContent = 'Checking photo…';
    try {
      const blob = await source;
      const bitmap = await createImageBitmap(blob);
      try {
        if (viewDraft.request !== request) return;
        viewDraft.photo = blob;
        viewDraft.photoType = photoType;
        const { classify } = await import('./classifier.js');
        viewDraft.suggestion = await classify(bitmap);
      } catch {
        if (viewDraft.request === request) viewDraft.suggestion = 'Model unavailable · review manually';
      } finally {
        bitmap.close();
      }
    } catch {
      if (viewDraft.request === request) status.textContent = 'This photo could not be opened. Try a JPEG or PNG.';
    } finally {
      if (viewDraft.request === request) {
        viewDraft.loading = false;
        if (status.isConnected && viewDraft.photo) report();
        else if (save.isConnected) save.disabled = false;
      }
    }
  }
  photo.onchange = () => {
    if (photo.files[0]) processPhoto(photo.files[0], 'User photo');
  };
  use('sample', () => processPhoto(fetch(sample).then((response) => {
    if (!response.ok) throw new Error('Photo unavailable');
    return response.blob();
  }), 'Sample photo'));
  use('gps', () => {
    if (!navigator.geolocation) {
      locationStatus.textContent = 'Location is unavailable in this browser. You can use the demo location.';
      return;
    }
    const request = Symbol();
    viewDraft.locationRequest = request;
    locationStatus.textContent = 'Getting location…';
    navigator.geolocation.getCurrentPosition(({ coords }) => {
      if (viewDraft.locationRequest !== request) return;
      viewDraft.point = { latitude: coords.latitude, longitude: coords.longitude, accuracy: coords.accuracy, source: 'Device location' };
      if (locationStatus.isConnected) locationStatus.textContent = 'Device location · ' + coordinates(viewDraft.point);
    }, () => {
      if (viewDraft.locationRequest === request) locationStatus.textContent = 'Could not get location. Check browser permission or use the demo location.';
    }, { enableHighAccuracy: true, timeout: 12000 });
  });
  use('demo-gps', () => {
    viewDraft.locationRequest = undefined;
    viewDraft.point = { ...station, source: 'Demo location' };
    locationStatus.textContent = 'Demo location · ' + coordinates(station);
  });
  use('camera', async () => {
    try {
      const camera = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' } } });
      if (!modal.isConnected) {
        camera.getTracks().forEach((track) => track.stop());
        return;
      }
      stopCamera();
      stream = camera;
      video.srcObject = stream;
      if (!modal.open) modal.showModal();
    } catch {
      status.textContent = 'Camera unavailable. Allow camera access or choose a photo.';
    }
  });
  modal.onclose = stopCamera;
  use('close-camera', () => modal.close());
  use('snap', () => {
    if (!video.videoWidth) return;
    const canvas = document.createElement('canvas');
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    canvas.getContext('2d').drawImage(video, 0, 0);
    modal.close();
    processPhoto(new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', .9)), 'Camera photo');
  });
  use('save', async () => {
    if (!viewDraft.photo || !viewDraft.point) {
      savedStatus.textContent = 'Add a photo and a location to save your sighting.';
      return;
    }
    viewDraft.saving = true;
    save.disabled = true;
    try {
      const sighting = { id: crypto.randomUUID(), savedAt: Date.now(), review: 'Pending', ...Object.fromEntries(
        ['photo', 'photoType', 'point', 'notes', 'suggestion'].map((key) => [key, viewDraft[key]])
      ) };
      await saveSighting(sighting);
      linkedReport = sighting.id;
      draft = {};
      if (save.isConnected) {
        app.innerHTML = introduction('Sighting saved', 'Your photo and location are available in Ranger Review in this browser.') +
          '<section class="card actions"><a class="button" href="#trail">Find the boot-cleaning station</a><a href="#review/' + sighting.id + '">View sighting</a><button id="another" class="secondary">Report another</button></section>';
        use('another', report);
      }
    } catch {
      viewDraft.saving = false;
      savedStatus.textContent = 'The sighting could not be saved. Please try again.';
      save.disabled = false;
    }
  });
}

function trail() {
  app.innerHTML = introduction('Brush your boots', 'A quick clean helps keep seeds from hitching a ride to the next trail.') +
    '<section class="card"><h2>Golden Phoenix demo station</h2><p>This is a demonstration location.</p><div class="actions"><a class="button secondary" target="_blank" rel="noopener" href="' + maps(station) + '">Open in Google Maps</a><a class="button" href="#clean">Check in with station QR</a><a href="' + asset('demo-boot-brush-qr.pdf') + '" target="_blank" rel="noopener">Printable demo QR</a></div></section>';
}

function cleaning() {
  app.innerHTML = introduction('Station check-in', 'Scan the station QR to identify the boot brush and open the cleaning challenge.') +
    '<section class="card"><div id="scan"><div class="actions"><button id="scan-camera">Scan with camera</button><label class="button secondary">Upload QR image<input id="qr-photo" type="file" accept="image/*"></label><button id="demo-qr" class="plain">Try demo check-in</button></div><video id="qr-video" playsinline autoplay muted hidden></video></div><p id="qr-status" role="status"></p><div id="challenge"></div></section>';
  const view = renderId;
  const scan = app.querySelector('#scan');
  const status = app.querySelector('#qr-status');
  const video = app.querySelector('#qr-video');
  const file = app.querySelector('#qr-photo');
  const challenge = app.querySelector('#challenge');
  const canvas = document.createElement('canvas');
  const ctx = canvas.getContext('2d', {willReadFrequently: true});
  let open = true;
  let taps = 0;
  let source;
  const linkedSighting = linkedReport;

  function decode(image, width, height) {
    const scale = Math.min(1, 900 / Math.max(width, height));
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    ctx.drawImage(image, 0, 0, canvas.width, canvas.height);
    const { data } = ctx.getImageData(0, 0, canvas.width, canvas.height);
    return jsQR(data, canvas.width, canvas.height)?.data;
  }
  function checkIn(code, method) {
    if (!open || view !== renderId) return;
    if (code !== stationCode) {
      status.textContent = 'This QR does not match the Golden Phoenix demo station.';
      return;
    }
    open = false;
    source = method;
    stopCamera();
    scan.hidden = true;
    status.textContent = 'Checked in · ' + source;
    challenge.innerHTML = '<h2>Boot brush challenge</h2><p>Brush dirt and seeds off soles and treads. Tap once per demo brush stroke.</p><progress aria-label="Brush strokes" value="0" max="5"></progress><p id="stroke-count" role="status">0 of 5 strokes</p><button id="brush">Brush</button><button id="finish" class="secondary" disabled>Log boot cleaning</button>';
    const progress = challenge.querySelector('progress');
    const count = challenge.querySelector('#stroke-count');
    const brush = challenge.querySelector('#brush');
    const finish = challenge.querySelector('#finish');
    brush.onclick = () => {
      taps += 1;
      progress.value = taps;
      count.textContent = taps + ' of 5 strokes';
      brush.disabled = taps >= 5;
      finish.disabled = taps < 5;
    };
    finish.onclick = async () => {
      finish.disabled = true;
      const event = { id: crypto.randomUUID(), savedAt: Date.now(), station: 'gp-demo-01', source, sightingId: linkedSighting };
      try {
        await recordCleaning(event);
        receipt = event;
        if (view === renderId) showReceipt();
      } catch {
        status.textContent = 'Could not save the cleaning. Try again.';
        finish.disabled = false;
      }
    };
  }
  use('demo-qr', () => checkIn(stationCode, 'Demo check-in'));
  file.onchange = async () => {
    if (!file.files[0]) return;
    try {
      const bitmap = await createImageBitmap(file.files[0]);
      try {
        const code = decode(bitmap, bitmap.width, bitmap.height);
        if (code) checkIn(code, 'QR image');
        else status.textContent = 'No QR found. Try a clear close-up of the code.';
      } finally {
        bitmap.close();
      }
    } catch {
      status.textContent = 'The QR image could not be opened.';
    }
  };
  use('scan-camera', async () => {
    try {
      const camera = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' } } });
      if (view !== renderId || !open) {
        camera.getTracks().forEach((track) => track.stop());
        return;
      }
      stopCamera();
      stream = camera;
      video.srcObject = stream;
      video.hidden = false;
      status.textContent = 'Point the camera at the station QR.';
      function scanFrame() {
        if (view !== renderId || !open) return;
        const code = video.videoWidth && decode(video, video.videoWidth, video.videoHeight);
        if (code) checkIn(code, 'Camera QR');
        if (open) frame = requestAnimationFrame(scanFrame);
      }
      frame = requestAnimationFrame(scanFrame);
    } catch {
      status.textContent = 'Camera unavailable. You can upload a QR image or try the demo check-in.';
    }
  });

  function showReceipt() {
    app.innerHTML = introduction('Boot cleaning logged', 'Thanks for brushing your boots before continuing.') +
      '<section class="card"><h2>Golden Phoenix demo station</h2><p>' + new Date(receipt.savedAt).toLocaleString() +
      ' · ' + escape(receipt.source) + '</p><a class="button" href="#review">Open Ranger Review</a></section>';
  }
}

async function review(id, view) {
  const sightings = await listSightings();
  if (view !== renderId) return;
  if (id) {
    const report = sightings.find((entry) => entry.id === id);
    if (!report) {
      app.innerHTML = introduction('Sighting unavailable', 'This sighting may have been saved in another browser.') + '<a href="#review">Back to Ranger Review</a>';
      return;
    }
    const point = coordinates(report.point);
    app.innerHTML = '<a href="#review">← Ranger Review</a>' + introduction('Review sighting', escape(report.suggestion)) +
      '<section class="card"><img class="detail-image" src="' + objectUrl(report.photo) + '" alt="Sighting photo"><p>' + escape(report.photoType) + ' · ' + new Date(report.savedAt).toLocaleString() +
      '</p><p>' + escape(report.point.source) + ' · <a href="' + maps(report.point) + '" target="_blank" rel="noopener">' + point + '</a>' + (report.point.accuracy ? ' (±' + Math.round(report.point.accuracy) + ' m)' : '') + '</p><p class="note">' + escape(report.notes || 'No notes') +
      '</p><p id="review-status" role="status">' + escape(report.review) + '</p><div class="actions"><button id="verify">Mark verified</button><button id="followup" class="secondary">Needs follow-up</button></div></section>';
    const update = async (state) => {
      const status = app.querySelector('#review-status');
      try {
        await saveSighting({ ...report, review: state });
        status.textContent = state;
      } catch {
        status.textContent = 'Could not save review status.';
      }
    };
    use('verify', () => update('Verified'));
    use('followup', () => update('Needs follow-up'));
    return;
  }
  app.innerHTML = introduction('Ranger Review', 'Review photo reports saved in this browser. Reports stay on this device.') +
    (sightings.length ? '<div class="report-list">' + sightings.map((report) =>
      '<a class="card report" href="#review/' + encodeURIComponent(report.id) + '"><img alt="" src="' + objectUrl(report.photo) + '"><div><strong>' + escape(report.suggestion) +
      '</strong><p>' + escape(report.point.source) + ' · ' + coordinates(report.point) + '</p><span class="small">' + escape(report.review) + '</span></div></a>'
    ).join('') + '</div>' : '<section class="card"><p>No sightings saved yet.</p><a class="button" href="#report">Report a sighting</a></section>');
}

async function render() {
  const view = ++renderId;
  stopCamera();
  urls.splice(0).forEach((url) => URL.revokeObjectURL(url));
  const [route, id] = location.hash.slice(1).split('/');
  const page = route === 'clean' ? 'trail' : ['trail', 'review'].includes(route) ? route : 'report';
  document.querySelectorAll('nav a').forEach((link) => {
    if (link.hash === '#' + page) link.setAttribute('aria-current', 'page');
    else link.removeAttribute('aria-current');
  });
  app.setAttribute('aria-busy', 'true');
  try {
    if (route === 'trail') trail();
    else if (route === 'clean') cleaning();
    else if (route === 'review') await review(id, view);
    else report();
  } catch {
    if (view === renderId) app.textContent = 'Could not open this view. Check browser storage permissions and reload.';
  } finally {
    if (view === renderId) app.setAttribute('aria-busy', 'false');
  }
}

window.addEventListener('hashchange', render);
window.addEventListener('pagehide', stopCamera);
render();
