// 200 ta tasodifiy 120 kunlik ssenariy: ilova yopilishi, qisman javob, snooze, qayta yuklash.
const assert=require('assert'),S=require('../app/src/main/assets/scheduler.js');
const H=3600000,words=[...Array(300).keys()];
let seed=1; const rnd=()=>(seed=seed*48271%2147483647)/2147483647;
for(let run=0;run<200;run++){
  let s=S.create(), t=new Date(2027,0,1).getTime(), opened=new Set(), ends={};
  while(t<new Date(2027,4,1).getTime()){
    S.tick(s,t,words); const snap=JSON.stringify(s); S.tick(s,t,words); assert.equal(JSON.stringify(s),snap,'idempotent');
    s.groups.forEach(g=>{ if(g.dailyOpenedDay) opened.add(g.groupId+':'+g.dailyOpenedDay); });
    const p=S.next(s,t);
    if(p){ assert(p.words.length>=1&&p.words.length<=3);
      if(s.lock.globalReviewLock) assert.equal(p.type,'review');
      const r=rnd();
      if(r<.1) S.snooze(s,p.key,t); else if(r<.8) S.complete(s,p.key,r<.2?p.words.slice(0,1):p.words,t); }
    const w=S.nextWakeAt(s,t); assert(w>=t,'uyg\'onish vaqti');
    const all=s.groups.flatMap(g=>g.wordIds); assert.equal(new Set(all).size,all.length,'so\'z takrori');
    const inB=s.batches.flatMap(b=>b.groupIds); assert.equal(new Set(inB).size,inB.length,'guruh takrori');
    assert(s.batches.filter(b=>b.status==='active').length<=1);
    s.batches.forEach(b=>{ const gs=b.groupIds.map(i=>s.groups[i-1]); if(b.completedAt&&b.status==='waiting') assert.equal(new Set(gs.map(g=>g.stageEndsAt)).size,1,'birga o\'tish'); });
    s=JSON.parse(JSON.stringify(s)); t+=Math.floor(rnd()<.02?rnd()*96*H:rnd()*2*H)+60000;
  }
  const days=s.groups.map(g=>g.dailyOpenedDay); assert.equal(new Set(days).size,days.length,'kuniga bitta');
  assert(s.batches.some(b=>b.stageNumber===3),'12 kunlik bosqich');
}
console.log('SIM OK');
