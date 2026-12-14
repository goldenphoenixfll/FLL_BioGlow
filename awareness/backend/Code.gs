// Bound Google Apps Script: set SPREADSHEET_ID in Project Settings > Script Properties.
const FIELDS = ['id','timestamp','awareness','hiking','before','after','cleaning','willingness','features','aiUsage','suggestions'];
function doPost(e) {
 const lock=LockService.getScriptLock();lock.waitLock(30000);
 try {
  const raw=e && e.postData && e.postData.contents;
  if(!raw || raw.length>12000)throw Error('Invalid payload');
  const r=JSON.parse(raw);
  const choices={awareness:['Yes','No','Not sure'],hiking:['Weekly or more','Monthly','A few times a year','Rarely or never'],cleaning:['Always','Sometimes','Never','I do not visit trails'],willingness:['Yes','Maybe','No'],aiUsage:['Yes','No']};
  for(const key in choices)if(!choices[key].includes(r[key]))throw Error('Invalid '+key);
  if(!/^[\w-]{36}$/.test(r.id)||isNaN(Date.parse(r.timestamp)))throw Error('Invalid record');
  if(![1,2,3,4,5].includes(Number(r.before))||![1,2,3,4,5].includes(Number(r.after)))throw Error('Invalid ratings');
  if(typeof r.suggestions!=='string'||r.suggestions.length>1000||typeof r.features!=='string'||r.features.length>250)throw Error('Invalid text');
  const book=SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('SPREADSHEET_ID'));
  const sheet=book.getSheetByName('Responses')||book.insertSheet('Responses');
  if(sheet.getLastRow()===0)sheet.appendRow(['receivedAt',...FIELDS]);
  const existing=sheet.getLastRow()>1?sheet.getRange(2,2,sheet.getLastRow()-1,1).createTextFinder(r.id).matchEntireCell(true).findNext():null;
  if(!existing)sheet.appendRow([new Date().toISOString(),...FIELDS.map(k=>safeCell(r[k]))]);
  return ContentService.createTextOutput(JSON.stringify({ok:true})).setMimeType(ContentService.MimeType.JSON);
 }catch(err){console.error(err);return ContentService.createTextOutput(JSON.stringify({ok:false})).setMimeType(ContentService.MimeType.JSON);}
 finally{lock.releaseLock();}
}
function safeCell(v){const s=String(v==null?'':v);return /^[\s]*[=+\-@]/.test(s)?"'"+s:s;}
