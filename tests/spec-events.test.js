// TZ 11.2: hodisa ikki marta yozilmaydi.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const L=new Function(h.slice(h.indexOf('const EVENTLOG={'),h.indexOf('\nconst DB'))+';return EVENTLOG')();
const a=[{groupId:1,status:'locked'}];
const b=[{groupId:1,status:'active',reviewHistory:[{reviewId:'r1',success:true,timestamp:5}]}];
const x=L.diff(a,b,9);
assert.strictEqual(x.map(e=>e.type).join(),'unlocked,done');
assert.strictEqual(L.merge(L.merge([],x),x).length,2);
assert.strictEqual(L.diff(b,b,10).length,0);
console.log('PASS');
const w=(c,x)=>[{id:1,groupId:2,correctCount:c,wrongCount:x}];
assert.strictEqual(L.answers(w(0,0),w(2,1),9).map(e=>e.type).join(),'right,right,wrong');
assert.strictEqual(L.answers(w(2,1),w(2,1),10).length,0);
console.log('PASS answers');
