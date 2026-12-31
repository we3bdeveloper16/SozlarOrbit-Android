const assert=require('assert'),fs=require('fs'),vm=require('vm');
const dir=__dirname+'/../app/src/main/assets/',store={};
const ctx={console,DB:{KEYS:{WORDS:'w'},get:(k,d)=>k in store?JSON.parse(store[k]):d,set:(k,v)=>store[k]=JSON.stringify(v),
  groups:()=>[],words:()=>[...Array(25).keys()].map(i=>({id:i,en:'e'+i,uz:'u'+i}))}};
vm.createContext(ctx); for(const f of ['scheduler.js','v2.js']) vm.runInContext(fs.readFileSync(dir+f,'utf8'),ctx);
const a=vm.runInContext('V2.candidates()',ctx), b=vm.runInContext('V2.candidates()',ctx);
assert.equal(a.length,1); assert(/^group-\d+$/.test(a[0].key)); assert(a[0].dueAt>0);
assert.equal(b[0].key,a[0].key);
console.log('BRIDGE OK');
assert(vm.runInContext('V2.panel()',ctx).includes('1-guruh'));
const S=require(dir+'scheduler.js'),s=S.create(),w=[...Array(40).keys()];
for(let d=1;d<=5;d++) S.tick(s,new Date(2027,0,d).getTime(),w);
assert.equal(s.batches.length,2); assert.equal(s.batches[1].totalWords,10);
assert(vm.runInContext('V2.card()',ctx).includes('guruhlar'));
assert.equal(vm.runInContext("V2.addSentences('It is an apple.\\nit is an apple\\nI like apples. Pineapple is good.')",ctx),3);
assert.equal(vm.runInContext("V2.examples('apple',0).length",ctx),2);
assert(vm.runInContext('V2.stats()',ctx).includes('Jami so‘z'));
assert(vm.runInContext("V2.badge({id:999,en:'apple'})",ctx).includes('Navbatda'));
