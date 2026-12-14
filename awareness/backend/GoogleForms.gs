/** Standalone Apps Script receiver for the Golden Phoenix survey.
 * Run setupSurvey() once as the team account; deploy doPost as a web app.
 * Private form responses and spreadsheet remain owned by that account.
 */
const QUESTIONS = [
 ['awareness','Had you heard of stinknet before today?', ['Yes','No','Not sure']],
 ['hiking','How often do you hike or walk desert trails?', ['Weekly or more','Monthly','A few times a year','Rarely or never']],
 ['before','Before visiting the website: confidence identifying stinknet', ['1','2','3','4','5']],
 ['after','Now: confidence identifying stinknet', ['1','2','3','4','5']],
 ['cleaning','How often do you clean shoes at a trailhead?', ['Always','Sometimes','Never','I do not visit trails']],
 ['willingness','Would you use a trailhead shoe-cleaning station?', ['Yes','Maybe','No']],
 ['features','Which station features would help?', ['Boot brushes','Seed collection tray','Identification signs','QR plant identifier','Accessible design']],
 ['aiUsage','Did you try the AI identifier on this page?', ['Yes','No']],
 ['suggestions','What would make the station or this website better?', null]
];
function setupSurvey() {
 const props=PropertiesService.getScriptProperties();
 const lock=LockService.getScriptLock();lock.waitLock(30000);
 try {
  let formId=props.getProperty('FORM_ID');
  if(!formId){
   const form=FormApp.create('Golden Phoenix #61064 — Stinknet Trail Quest Survey');
   formId=form.getId();props.setProperty('FORM_ID',formId);
   form.setDescription('Help Golden Phoenix design a trailhead shoe-cleaning station. Anonymous student research: do not include personal information. Confidence is rated 1 (not confident) to 5 (very confident). Before confidence is retrospective and self-reported. Website submissions include consent to anonymous project use.');
   form.setCollectEmail(false).setLimitOneResponsePerUser(false).setPublishingSummary(false).setAllowResponseEdits(false);
   const map={};
   for(const [key,title,choices] of QUESTIONS){
    let item;
    if(key==='features')item=form.addCheckboxItem().setTitle(title).setChoiceValues(choices);
    else if(!choices)item=form.addParagraphTextItem().setTitle(title);
    else item=form.addMultipleChoiceItem().setTitle(title).setChoiceValues(choices).setRequired(true);
    map[key]=item.getId();
   }
   map.id=form.addTextItem().setTitle('Website response ID (automatic)').getId();
   map.timestamp=form.addTextItem().setTitle('Website submission time (automatic)').getId();
   props.setProperty('ITEM_MAP',JSON.stringify(map));
  }
  const form=FormApp.openById(formId);
  let sheetId=props.getProperty('SPREADSHEET_ID');
  if(!sheetId){const book=SpreadsheetApp.create('Golden Phoenix #61064 — Stinknet Survey Responses');sheetId=book.getId();props.setProperty('SPREADSHEET_ID',sheetId);}
  let destinationId='';try{destinationId=form.getDestinationId();}catch(e){}
  if(destinationId!==sheetId)form.setDestination(FormApp.DestinationType.SPREADSHEET,sheetId);
  const book=SpreadsheetApp.openById(sheetId);
  if(!book.getSheetByName('Delivery log'))book.insertSheet('Delivery log').appendRow(['Website response ID','Google Forms response ID','Received at']);
  console.log(JSON.stringify({formEditUrl:form.getEditUrl(),spreadsheetUrl:book.getUrl(),ready:!!props.getProperty('ITEM_MAP')}));
 }finally{lock.releaseLock();}
}
function doPost(e){
 const lock=LockService.getScriptLock();lock.waitLock(30000);
 try{
  const raw=e && e.postData && e.postData.contents;if(!raw||raw.length>12000)throw Error('Invalid payload');
  const r=JSON.parse(raw);
  if(!/^[a-f0-9-]{36}$/i.test(r.id)||typeof r.timestamp!=='string'||isNaN(Date.parse(r.timestamp)))throw Error('Invalid record');
  for(const [key,,choices]of QUESTIONS){
   if(key==='features'){
    if(typeof r.features!=='string'||r.features.length>250)throw Error('Invalid features');
    if(r.features&&r.features.split('; ').some(v=>!choices.includes(v)))throw Error('Unknown feature');
   }else if(choices&&!choices.includes(String(r[key])))throw Error('Invalid '+key);
  }
  if(typeof r.suggestions!=='string'||r.suggestions.length>1000)throw Error('Invalid suggestions');
  const props=PropertiesService.getScriptProperties(),form=FormApp.openById(props.getProperty('FORM_ID'));
  const map=JSON.parse(props.getProperty('ITEM_MAP'));
  const book=SpreadsheetApp.openById(props.getProperty('SPREADSHEET_ID')),log=book.getSheetByName('Delivery log');
  const duplicate=log.getLastRow()>1&&log.getRange(2,1,log.getLastRow()-1,1).createTextFinder(r.id).matchEntireCell(true).findNext();
  if(!duplicate){
   // Check Forms too: a previous write may have succeeded before the delivery-log write failed.
   const found=form.getResponses().some(response=>{const item=response.getResponseForItem(form.getItemById(map.id));return item&&item.getResponse()===r.id;});
   if(!found){
    const response=form.createResponse();
    for(const [key]of QUESTIONS){
     const item=form.getItemById(map[key]);
     if(key==='features'){if(r.features)response.withItemResponse(item.asCheckboxItem().createResponse(r.features.split('; ')));}
     else if(key==='suggestions'){if(r.suggestions)response.withItemResponse(item.asParagraphTextItem().createResponse(safeText(r.suggestions)));}
     else response.withItemResponse(item.asMultipleChoiceItem().createResponse(String(r[key])));
    }
    response.withItemResponse(form.getItemById(map.id).asTextItem().createResponse(r.id));
    response.withItemResponse(form.getItemById(map.timestamp).asTextItem().createResponse(r.timestamp));
    const saved=response.submit();log.appendRow([r.id,saved.getId(),new Date().toISOString()]);
   }
  }
  return jsonResult({ok:true,id:r.id});
 }catch(err){console.error(err);return jsonResult({ok:false});}
 finally{lock.releaseLock();}
}
function safeText(v){return /^[\s]*[=+\-@]/.test(v)?"'"+v:v;}
function jsonResult(value){return ContentService.createTextOutput(JSON.stringify(value)).setMimeType(ContentService.MimeType.JSON);}
