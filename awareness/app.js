'use strict';
const $ = id => document.getElementById(id);
const MODEL = 'https://teachablemachine.withgoogle.com/models/OoO-oNaHsh/';
const KEY = 'gp61064-awareness-v1';
const fields = ['id','timestamp','awareness','hiking','before','after','cleaning','willingness','features','aiUsage','suggestions'];
const endpoint = window.STINKNET_CONFIG?.surveyEndpoint || '';
let modelPromise, stream, currentPhoto, busy = false;
const image = $('preview'), video = $('video');
function stopCamera() { if(stream) stream.getTracks().forEach(t=>t.stop()); stream=null; video.srcObject=null; video.hidden=true; $('snap').hidden=$('stop').hidden=true; $('placeholder').hidden=!!currentPhoto; image.hidden=!currentPhoto; }
$('stop').onclick=stopCamera;
window.addEventListener('pagehide',stopCamera);
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopCamera();});
async function predict() {
 if(!currentPhoto || busy)return;
 busy=true; $('retry').hidden=true; $('scores').replaceChildren(); $('result-title').textContent='Checking your photo…'; $('model-status').textContent='Loading model and calculating scores…';
 try {
  if(!window.tmImage)throw Error('AI libraries unavailable');
  modelPromise ||= tmImage.load(MODEL+'model.json',MODEL+'metadata.json').catch(e=>{modelPromise=null;throw e;});
  const model=await modelPromise;
  const predictions=await model.predict(currentPhoto);
  predictions.sort((a,b)=>b.probability-a.probability);
  $('result-title').textContent=predictions[0].probability<.8?'Uncertain — compare the features.':predictions[0].className==='stinknet'?'The model suggests stinknet.':'The model suggests nonstinknet.';
  $('model-status').textContent='Model scores — these are not a guarantee of correct identification.';
  for(const p of predictions){
   const row=document.createElement('div');row.className='score';
   const label=document.createElement('label'); const name=document.createElement('span');name.textContent=p.className==='nonstinknet'?'Nonstinknet':p.className==='stinknet'?'Stinknet':p.className;
   const value=document.createElement('strong');value.textContent=(p.probability*100).toFixed(1)+'%';label.append(name,value);
   const bar=document.createElement('progress');bar.max=1;bar.value=p.probability;bar.setAttribute('aria-label',name.textContent+' model score');row.append(label,bar);$('scores').append(row);
  }
 }catch(e){console.error(e);$('result-title').textContent='Identification unavailable.';$('model-status').textContent='Check your connection and try again. You can still use the Learn section.';$('retry').hidden=false;}
 finally{busy=false;}
}
$('retry').onclick=predict;
async function showPhoto(src){
 stopCamera();$('upload').disabled=$('sample').disabled=$('camera').disabled=true;
 try{const next=new Image();next.src=src;await next.decode();currentPhoto=next;image.src=src;image.hidden=false;$('placeholder').hidden=true;await predict();}
 catch(e){$('model-status').textContent='This photo could not be opened. Try a JPEG, PNG, or WebP.';}
 finally{if(src.startsWith('blob:'))URL.revokeObjectURL(src);$('upload').disabled=$('sample').disabled=$('camera').disabled=false;}
}
$('upload').onchange=()=>{const file=$('upload').files[0];if(!file)return;if(file.size>20*1024*1024){$('model-status').textContent='Choose a photo smaller than 20 MB.';return;}showPhoto(URL.createObjectURL(file));$('upload').value='';};
$('sample').onclick=()=>showPhoto('assets/stinknet.jpg');
$('camera').onclick=async()=>{
 try{stopCamera();stream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});video.srcObject=stream;video.hidden=false;image.hidden=true;$('placeholder').hidden=true;$('snap').hidden=$('stop').hidden=false;await video.play();}
 catch(e){stopCamera();$('model-status').textContent='Camera unavailable. Allow camera access in your browser, or choose a photo.';}
};
$('snap').onclick=()=>{if(!video.videoWidth)return;const canvas=document.createElement('canvas');canvas.width=video.videoWidth;canvas.height=video.videoHeight;canvas.getContext('2d').drawImage(video,0,0);showPhoto(canvas.toDataURL('image/jpeg',.9));};
for(const select of document.querySelectorAll('.confidence'))for(let n=1;n<=5;n++){const option=new Option(n+(n===1?' — not confident':n===5?' — very confident':''),n);select.add(option);}
$('storage-notice').textContent=endpoint?'Your response is saved in this browser. We will also attempt to send it to Golden Phoenix’s Google Form and private response spreadsheet. No photo is included. Please do not include personal information.':'Your response stays in this browser only. Central collection is not connected yet. To share feedback with the team, download the local CSV and give it to them. No photo is saved with your response.';
function readResponses(){const rows=JSON.parse(localStorage.getItem(KEY)||'[]');if(!Array.isArray(rows))throw Error('Invalid saved data');return rows;}
function stats(){try{const rows=readResponses(),n=rows.length;const yes=rows.filter(r=>r.willingness==='Yes').length;const gain=n?rows.reduce((s,r)=>s+Number(r.after)-Number(r.before),0)/n:0;$('stats').replaceChildren();for(const [v,t]of [[n,'responses on this device'],[n?Math.round(100*yes/n)+'%':'—','would use a station (Yes only)'],[n?(gain>=0?'+':'')+gain.toFixed(1):'—','average confidence change (1–5 scale)']]){const p=document.createElement('p'),strong=document.createElement('strong');strong.textContent=v;p.append(strong,document.createTextNode(t));$('stats').append(p);}}catch(e){$('stats').textContent='Local storage is unavailable or saved data could not be read. Use a browser that allows site storage.';}}
$('survey-form').onsubmit=async event=>{
 event.preventDefault();const form=event.currentTarget,button=form.querySelector('[type=submit]');button.disabled=true;
 const data=new FormData(form);const row=Object.fromEntries(['awareness','hiking','before','after','cleaning','willingness','aiUsage','suggestions'].map(k=>[k,data.get(k)]));row.features=data.getAll('features').join('; ');row.id=crypto.randomUUID();row.timestamp=new Date().toISOString();
 try{const rows=readResponses();rows.push(row);localStorage.setItem(KEY,JSON.stringify(rows));}
 catch(e){$('survey-status').textContent='Could not save your response. Browser storage may be disabled or full. Your answers remain in the form.';button.disabled=false;return;}
 stats();form.reset();$('survey-status').textContent='Saved in this browser. Thank you for helping our team!';
 if(endpoint){try{await fetch(endpoint,{method:'POST',mode:'no-cors',headers:{'Content-Type':'text/plain;charset=utf-8'},body:JSON.stringify(row)});$('survey-status').textContent='Saved in this browser. Delivery to the team was attempted, but this browser cannot confirm receipt. Keep your CSV as a backup.';}catch(e){$('survey-status').textContent='Saved in this browser, but could not send to the team. Download the local CSV as a backup.';}}
 button.disabled=false;
};
function csvCell(value){let s=String(value??'');if(/^[\s]*[=+\-@]/.test(s))s="'"+s;return '"'+s.replaceAll('"','""')+'"';}
$('export').onclick=()=>{try{const rows=readResponses();if(!rows.length){$('survey-status').textContent='No local responses to export yet.';return;}const csv='\uFEFF'+[fields.join(','),...rows.map(r=>fields.map(f=>csvCell(r[f])).join(','))].join('\r\n');const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'}));const a=document.createElement('a');a.href=url;a.download='golden-phoenix-stinknet-survey.csv';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);}catch(e){$('survey-status').textContent='Could not read local responses.';}};
$('clear').onclick=()=>{if(!confirm('Delete all survey responses saved in this browser? Export a CSV first if you want to keep them.'))return;try{localStorage.removeItem(KEY);stats();$('survey-status').textContent='Local responses deleted. Any previously sent spreadsheet responses are unaffected.';}catch(e){$('survey-status').textContent='Could not delete local responses.';}};
stats();
