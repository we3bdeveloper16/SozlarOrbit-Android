// Birinchi so'zdanoq interval; tugallanmagan mashq muddatni o'zgartirmaydi.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const cut=(a,b)=>{const i=h.indexOf(a);return h.slice(i,h.indexOf(b,i))};
const body=cut('  sequence(group){','  timeStatus(group, now){')+cut('  startImportedGroup(group, now){','  completeLearning(group, now){')+cut('  isOpen(g, now){','  unlockNext(groups){');
const seq=[{key:'1h',ms:36e5},{key:'3h',ms:108e5}];
const S=new Function('INTERVALS','scheduleMode','DB','localStorage','return {uid:()=>"x",'+body+'}')(seq,()=>'auto',{settings:()=>({}),logActivity(){}},{getItem:()=>'1',setItem(){}});
const mk=id=>({groupId:id,groupType:'custom',status:'building',wordIds:['a'],targetSize:15,intervalIndex:-1});
const g=[mk(1),mk(2)]; S.reconcileSequentialUnlocks(g);
assert.strictEqual(g[0].status,'active'); assert.strictEqual(g[1].status,'locked');
assert(S.isOpen(g[0],Date.now()));
const due=g[0].nextReviewAt; assert(!S.isOpen(g[0],due+1));
S.completeReview(g[0],{success:false,now:due+1});
assert.strictEqual(g[0].nextReviewAt,due); assert.strictEqual(g[0].intervalIndex,0);
console.log('PASS');
