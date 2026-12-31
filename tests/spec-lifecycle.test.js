// TZ 1, 4, 6, 21: yuklash, ketma-ket ochilish, yangi sikl.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const cut=(a,b)=>{const i=h.indexOf(a);return h.slice(i,h.indexOf(b,i))};
const body=cut('  sequence(group){','  timeStatus(group, now){')+cut('  startImportedGroup(group, now){','  completeLearning(group, now){')+cut('  reconcileSequentialUnlocks(groups){','  unlockNext(groups){');
const seq=[{key:'1h',ms:36e5},{key:'3h',ms:108e5}];
const S=new Function('INTERVALS','scheduleMode','DB','localStorage','return {uid:()=>"x",'+body+'}')(seq,()=>'auto',{settings:()=>({}),logActivity(){}},{getItem:()=>'1',setItem(){}});
const mk=id=>({groupId:id,status:'ready',wordIds:[1],targetSize:1,intervalIndex:-1});
const g=[mk(1),mk(2),mk(3)], st=()=>g.map(x=>x.status).join();
const done=(x,success=true)=>{S.completeReview(x,{success,now:Date.now()});S.reconcileSequentialUnlocks(g)};
S.reconcileSequentialUnlocks(g); S.reconcileSequentialUnlocks(g);
assert.strictEqual(st(),'active,locked,locked');
done(g[0],false); assert.strictEqual(st(),'active,locked,locked');
done(g[0]); assert.strictEqual(st(),'active,active,locked');
done(g[1]); assert.strictEqual(st(),'active,active,active');
done(g[0]); assert.strictEqual(g[0].intervalIndex,0); assert.strictEqual(g[0].cycle,2);
assert.strictEqual(st(),'active,active,active');
console.log('PASS');
