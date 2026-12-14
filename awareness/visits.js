'use strict';
(() => {
 const output=document.getElementById('visit-count');
 const detail=document.getElementById('visit-detail');
 const endpoint=window.STINKNET_CONFIG?.surveyEndpoint;
 if(!output || !endpoint)return;
 const key='gp61064-counted-visit-v1';
 let counted=false;
 try{counted=sessionStorage.getItem(key)==='yes';}catch(e){}
 const script=document.createElement('script');
 let finished=false;
 function fail(){if(finished)return;finished=true;output.textContent='Unavailable';detail.textContent='The visit counter is temporarily unavailable.';script.remove();}
 const timeout=setTimeout(fail,15000);
 window.stinknetVisitCount=data=>{
  if(finished)return;
  if(!data || !Number.isSafeInteger(data.count) || data.count<0){fail();return;}
  finished=true;clearTimeout(timeout);
  output.textContent=data.count.toLocaleString();
  let since='';
  if(data.since){const date=new Date(data.since);if(!isNaN(date))since=' since '+date.toLocaleDateString(undefined,{year:'numeric',month:'short',day:'numeric'});}
  detail.textContent='Visits'+since+'. Counts browser tab sessions, not unique people. Reloading this tab does not add a visit when session storage is available.';
  try{sessionStorage.setItem(key,'yes');}catch(e){}
  script.remove();
 };
 script.src=endpoint+'?action='+(counted?'count':'visit')+'&_='+Date.now();
 script.onerror=()=>{clearTimeout(timeout);fail();};
 document.head.append(script);
})();
