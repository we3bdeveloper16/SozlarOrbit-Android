const assert=require('assert'),S=require('../app/src/main/assets/scheduler.js');
const H=3600000,D=24*H,words=[...Array(400).keys()],day=(n,h=0)=>new Date(2027,0,n,h).getTime();
let s=S.create(); for(let d=1;d<=8;d++) S.tick(s,day(d),words);
assert(s.lock.globalReviewLock);
function run(t){ let n=0; while(s.lock.globalReviewLock){const p=S.next(s,t);assert.equal(p.type,'review');
  assert.equal(S.nextWakeAt(s,t),t); S.complete(s,p.key,p.words,t); s=JSON.parse(JSON.stringify(s)); n++; t+=H;} assert.equal(n,10); return t-H; }
let end=run(day(8));
const g1=()=>s.groups[0], b1=()=>s.batches[0];
assert.equal(g1().stageEndsAt,end+8*D);
function until(){ for(let d=9;d<80;d++){ S.tick(s,day(d,12),words);
  if(s.lock.globalReviewLock){ if(s.lock.activeBatchId===1) return day(d,12); run(day(d,12)); } } assert.fail('blok yo\'q'); }
end=run(until()); assert.equal(g1().stageEndsAt,end+12*D); assert.equal(b1().stageNumber,3);
assert.equal(new Set(s.batches.flatMap(b=>b.groupIds)).size,s.batches.length*3);
// lock paytida yangi guruh ochiladi, kundalik pop-up chiqmaydi
s=S.create(); for(let d=1;d<=8;d++) S.tick(s,day(d),words);
assert.equal(s.groups.length,8); assert.equal(S.next(s,day(8)).type,'review');
// kundalik so'zlar orasida 1 soat
s=S.create(); S.tick(s,day(1),words); let p=S.next(s,day(1)); S.complete(s,p.key,p.words,day(1));
assert.equal(S.next(s,day(1)),null); assert.equal(S.nextWakeAt(s,day(1)),day(1,1));
// migratsiya
const m=S.migrate([{status:'active',nextReviewAt:2,wordIds:words.slice(15,30)},{status:'active',nextReviewAt:1,wordIds:words.slice(0,15)},{status:'new',wordIds:[99]}],day(1));
assert.equal(m.groups.length,3); assert.equal(m.groups[0].wordIds[0],0);
S.tick(m,day(1),words); assert.equal(m.batches.length,1); assert.equal(m.groups.length,4);
console.log('FULL OK');
