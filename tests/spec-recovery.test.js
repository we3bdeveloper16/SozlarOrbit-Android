// TZ 15: buzilgan holatlarni xavfsiz tiklash.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const R=new Function(h.slice(h.indexOf('const RECOVERY={'),h.indexOf('RECOVERY.run();'))+';return RECOVERY')();
const seq=()=>[{key:'1h',ms:100}];
const g=[{groupId:1,status:'active'},{groupId:2,status:'active',frozen:true},{groupId:3,status:'locked'}];
const r=R.repair(g,['group-1','group-1','group-3','group-9','group-2'],seq,5);
assert.strictEqual(g[0].nextReviewAt,105);
assert.strictEqual(g[1].frozenRemainingMs,300000);
assert.deepStrictEqual(r.queue,['group-1','group-2']);
assert.strictEqual(R.repair(g,r.queue,seq,9).fixed.length,0);
console.log('PASS');
