// TZ 8: 6 bosqich va eski bosqichlarni ko'chirish.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const i=h.indexOf('const INTERVALS = ['), j=h.indexOf('g.currentInterval=INTERVALS[k].key; return g;',i);
const [I,mig]=new Function(h.slice(i,h.indexOf('\n}\n',j)+3)+'return [INTERVALS,migrateStage]')();
assert.strictEqual(I.map(x=>x.key).join(),'1h,3h,6h,1d,3d,7d');
for(const [old,now] of [['1h','1h'],['12h','6h'],['2.6d','1d'],['6d','3d'],['7d','7d']]){
  const g=mig({currentInterval:old,nextReviewAt:5}); mig(g);
  assert.strictEqual(g.currentInterval,now); assert.strictEqual(g.nextReviewAt,5);
}
console.log('PASS');
