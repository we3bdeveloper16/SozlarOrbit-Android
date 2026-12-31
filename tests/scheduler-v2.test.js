const assert=require('assert'),S=require('../app/src/main/assets/scheduler.js');
const H=3600000,words=[...Array(100).keys()],day=(n,h=0)=>new Date(2027,0,n,h).getTime();
let s=S.create();
for(let d=1;d<=3;d++){S.tick(s,day(d),words);S.tick(s,day(d,1),words);assert.equal(s.groups.length,d);}
assert.equal(S.next(s,day(3,1)).words.length,1);
assert.equal(S.next(s,day(3,13)),null);
for(let d=4;d<=7;d++)S.tick(s,day(d),words);
assert(!s.lock.globalReviewLock);                 // G3 hali tayyor emas

S.tick(s,day(8),words);assert(s.lock.globalReviewLock);
let t=day(8),n=0,p;
S.snooze(s,'batch-1',t);assert.equal(S.next(s,t),null);t+=H;
while(s.lock.globalReviewLock){p=S.next(s,t);assert.equal(p.words.length,3);
  S.complete(s,p.key,p.words,t);S.complete(s,p.key,p.words,t);n++;t+=H;}
assert.equal(n,10);
const end=t-H;
s.groups.slice(0,3).forEach(g=>assert.equal(g.stageEndsAt,end+8*24*H));
assert.equal(S.next(s,end+H),null);
s=JSON.parse(JSON.stringify(s));S.tick(s,day(9),words);
assert(S.next(s,day(9)));
console.log('OK');
