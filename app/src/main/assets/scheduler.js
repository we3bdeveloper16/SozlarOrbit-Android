// Markaziy Scheduler: sof funksiyalar, holat JSON'da saqlanadi, vaqtlar ms timestamp.
(function(root){
const H=3600000, D=24*H, DAYS={1:4,2:8,3:12};
const midnight=(t,add=0)=>{const d=new Date(t);d.setHours(0,0,0,0);d.setDate(d.getDate()+add);return d.getTime();};
const create=()=>({groups:[],batches:[],snooze:{},lastOpenedDay:0,
  lock:{globalReviewLock:false,lockStartedAt:0,lockEndedAt:0,nextDailyResumeAt:0,activeBatchId:null}});
const active=s=>s.batches.find(b=>b.id===s.lock.activeBatchId);
const group=(s,id)=>s.groups.find(g=>g.groupId===id);

// Idempotent: bir xil "now" bilan necha marta chaqirilsa ham natija bir xil.
function tick(s,now,allWordIds){
  const today=midnight(now);
  // 1) eski kundalik guruhlar 4 kunlik kutishga
  s.groups.forEach(g=>{ if(g.status==='daily' && g.dailyOpenedDay<today){
    const at=midnight(g.dailyOpenedDay,1);
    Object.assign(g,{status:'waiting',currentStage:1,stageStartedAt:at,stageEndsAt:at+4*D});
    delete s.snooze['daily-'+g.groupId];
  }});
  // 2) kuniga faqat bitta yangi guruh (lock bunga ta'sir qilmaydi)
  if(s.lastOpenedDay<today){
    const used=new Set(s.groups.flatMap(g=>g.wordIds));
    const ids=allWordIds.filter(i=>!used.has(i)).slice(0,10);
    if(ids.length===10){
      s.groups.push({groupId:s.groups.length+1,wordIds:ids,groupType:'daily',status:'daily',currentStage:0,
        dailyOpenedDay:today,dailyOpenedAt:today,dailyExpiresAt:today+12*H,done:[],reviewBatchId:null,completedAt:0});
      s.lastOpenedDay=today;
    }
  }
  // 3) doimiy uchliklar: G1-G3, G4-G6, ...
  const taken=new Set(s.groups.flatMap(g=>g.wordIds)), over=allWordIds.every(w=>taken.has(w));
  for(let i=s.batches.reduce((n,b)=>n+b.groupIds.length,0);i+3<=s.groups.length||(over&&i<s.groups.length);i+=3){
    const gs=s.groups.slice(i,i+3), id=s.batches.length+1;
    gs.forEach(g=>g.reviewBatchId=id);
    s.batches.push({id,groupIds:gs.map(g=>g.groupId),totalWords:gs.reduce((n,g)=>n+g.wordIds.length,0),wordsPerSession:3,totalSessions:10,
      completedSessions:0,stageNumber:1,done:[],status:'waiting',startedAt:0,completedAt:0,nextSessionAt:0});
  }
  // 4) eng erta tayyor bo'lgan blok global lock oladi (uchala guruh tayyor bo'lsa)
  if(!s.lock.globalReviewLock && now>=s.lock.nextDailyResumeAt){
    const ready=b=>Math.max(...b.groupIds.map(id=>group(s,id).stageEndsAt||Infinity));
    const b=s.batches.filter(b=>b.status==='waiting'&&ready(b)<=now).sort((a,b)=>ready(a)-ready(b))[0];
    if(b){
      Object.assign(b,{status:'active',startedAt:now,done:[],completedSessions:0,nextSessionAt:now});
      Object.assign(s.lock,{globalReviewLock:true,lockStartedAt:now,activeBatchId:b.id});
    }
  }
  return s;
}
// Hozir ko'rsatiladigan bitta pop-up (yoki null).
function next(s,now){
  const l=s.lock;
  if(l.globalReviewLock){
    const b=active(s), key='batch-'+b.id;
    if(now<Math.max(b.nextSessionAt,s.snooze[key]||0)) return null;
    const words=b.groupIds.flatMap(id=>group(s,id).wordIds).filter(w=>!b.done.includes(w)).slice(0,3);
    return {key,type:'review',words};
  }
  if(now<l.nextDailyResumeAt) return null;
  const g=s.groups.find(g=>g.status==='daily'&&now>=g.dailyOpenedAt&&now<g.dailyExpiresAt);
  if(!g) return null;
  const key='daily-'+g.groupId, word=g.wordIds.find(w=>!g.done.includes(w));
  return word===undefined||now<Math.max(g.nextWordAt||0,s.snooze[key]||0)?null:{key,type:'daily',words:[word]};
}
// Faqat javob berilgan so'zlar; takroriy hodisa ikki marta hisoblanmaydi.
function complete(s,key,wordIds,now){
  const cur=next(s,now);
  if(!cur||cur.key!==key) return s;
  const got=cur.words.filter(w=>wordIds.includes(w));
  if(!got.length) return s;
  delete s.snooze[key];
  if(cur.type==='daily'){
    const g=group(s,+key.slice(6)); g.done.push(...got); g.nextWordAt=now+H;
    if(g.done.length===g.wordIds.length) g.completedAt=now;
    return s;
  }
  const b=active(s); b.done.push(...got);
  b.completedSessions=Math.floor(b.done.length/3);
  if(got.length===cur.words.length) b.nextSessionAt=now+H;
  if(b.done.length===b.totalWords){
    b.stageNumber=Math.min(b.stageNumber+1,3); b.status='waiting'; b.completedAt=now;
    b.groupIds.forEach(id=>Object.assign(group(s,id),{currentStage:b.stageNumber,
      stageStartedAt:now,stageEndsAt:now+DAYS[b.stageNumber]*D}));
    Object.assign(s.lock,{globalReviewLock:false,lockEndedAt:now,activeBatchId:null,nextDailyResumeAt:midnight(now,1)});
  }
  return s;
}
function snooze(s,key,now,ms=15*60000){ s.snooze[key]=now+ms; return s; }
// Eski guruhlar: o'rganilgan so'zlar 10 talik guruhlarga, 4 kunlik kutishdan boshlanadi.
function migrate(oldGroups,now){
  const s=create();
  const ids=[...new Set((oldGroups||[]).filter(g=>g&&g.status==='active')
    .sort((a,b)=>(a.nextReviewAt||0)-(b.nextReviewAt||0)).flatMap(g=>g.wordIds||[]))];
  for(let i=0;i+10<=ids.length;i+=10)
    s.groups.push({groupId:s.groups.length+1,wordIds:ids.slice(i,i+10),groupType:'migrated',status:'waiting',
      currentStage:1,stageStartedAt:now,stageEndsAt:now+4*D,done:[],reviewBatchId:null,completedAt:0});
  return s;
}
// Android AlarmManager uchun keyingi uyg'onish vaqti.
function nextWakeAt(s,now){
  if(next(s,now)) return now;
  const t=[midnight(now,1),s.lock.nextDailyResumeAt];
  const b=active(s);
  if(b) t.push(Math.max(b.nextSessionAt,s.snooze['batch-'+b.id]||0));
  else s.batches.forEach(b=>t.push(Math.max(...b.groupIds.map(id=>group(s,id).stageEndsAt||0))));
  s.groups.filter(g=>g.status==='daily').forEach(g=>t.push(Math.max(g.nextWordAt||0,s.snooze['daily-'+g.groupId]||0)));
  return Math.min(...t.filter(x=>x>now));
}
const api={create,tick,next,complete,snooze,migrate,nextWakeAt};
if(typeof module!=='undefined') module.exports=api; else root.Scheduler=api;
})(this);
