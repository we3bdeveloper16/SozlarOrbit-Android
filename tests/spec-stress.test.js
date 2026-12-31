// TZ 16: 22-test va 16.1 stress (JS navbat mantig'i).
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const cut=(a,b)=>{const i=h.indexOf(a);return h.slice(i,h.indexOf(b,i))};
const M=60000, now=Date.now(), store={}; let groups=[];
const DB={get:(k,d)=>k in store?store[k]:d,set:(k,v)=>{store[k]=v},groups:()=>groups,saveGroups:g=>{groups=g},KEYS:{}};
const Q=new Function('DB',cut('const QUEUE={','const clockLeft=')+';return QUEUE')(DB);
const S=new Function('return {sequence:g=>g.seq,'+cut('  reschedule(group, oldMs, now){','  completeReview(group,')+'}')();
// 22: qo'lda o'zgartirish
const mk=due=>({status:'active',intervalIndex:0,nextReviewAt:due,seq:[{key:'5m',ms:5*M}]});
const a=mk(now+60*M); S.reschedule(a,60*M,now); assert.strictEqual(a.nextReviewAt,now+5*M);
const b=mk(now-M); S.reschedule(b,60*M,now); assert.strictEqual(b.nextReviewAt,now-M);
// 16.1: 10 ta muddati yetgan, 5 ta 5 daqiqadan kam, 5 ta uzoq
groups=Array.from({length:20},(_,i)=>({groupId:i+1,status:'active',
  nextReviewAt:i<10?now-(20-i)*M:i<15?now+3*M:now+60*M}));
const tasks=()=>groups.map(g=>({key:'group-'+g.groupId,kind:'group',groupId:g.groupId,priority:1,dueAt:g.nextReviewAt,frozen:g.frozen}));
store.so_queue_open_at=now; // navbat hozirgina to‘ldi
const seen=[];
for(let n=0;n<10;n++){
  Q.all=tasks(); Q.admit(tasks()); Q.freeze();
  assert(Q.ids.length<=3 && new Set(Q.ids).size===Q.ids.length);
  if(n===0) assert.strictEqual(groups.filter(g=>g.frozen).length,5);
  const head=Q.ids[0]; seen.push(head);
  groups.find(g=>'group-'+g.groupId===head).nextReviewAt=now+90*M;
}
assert.deepStrictEqual(seen,Array.from({length:10},(_,i)=>'group-'+(i+1)),'FIFO, hech biri yo‘qolmaydi');
Q.all=tasks(); Q.admit(tasks()); Q.freeze();
assert.strictEqual(groups.filter(g=>g.frozen).length,0);
assert.strictEqual(groups.length,20);
console.log('PASS');
