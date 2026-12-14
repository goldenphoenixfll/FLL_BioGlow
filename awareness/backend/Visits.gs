/** Public aggregate counter only. No survey answers or visitor identifiers are returned. */
function doGet(e) {
 const action=e && e.parameter && e.parameter.action;
 if(action!=='visit' && action!=='count')return ContentService.createTextOutput('Stinknet Trail Quest backend');
 const lock=LockService.getScriptLock();lock.waitLock(30000);
 try {
  const props=PropertiesService.getScriptProperties();
  let count=Number(props.getProperty('WEBSITE_VISITS')||0);
  if(!Number.isSafeInteger(count)||count<0)throw Error('Invalid stored count');
  let since=props.getProperty('WEBSITE_VISITS_SINCE');
  if(action==='visit'){
   count++;
   if(!since)since=new Date().toISOString();
   props.setProperties({WEBSITE_VISITS:String(count),WEBSITE_VISITS_SINCE:since});
  }
  // Fixed callback avoids reflecting executable user input. Only aggregate data is public.
  return ContentService.createTextOutput('window.stinknetVisitCount('+JSON.stringify({count:count,since:since})+');').setMimeType(ContentService.MimeType.JAVASCRIPT);
 }finally{lock.releaseLock();}
}
