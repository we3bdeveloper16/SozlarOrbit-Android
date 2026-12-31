const test=require('node:test'), assert=require('node:assert'), fs=require('fs'), path=require('path');
const html=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const src=html.slice(html.indexOf('const QUEUE={'), html.indexOf('const clockLeft='));
const NOW=1e12, M=60000;
function setup(groups){
  const store={}, clock={t:NOW};
  const DB={KEYS:{GROUPS:'g'}, get:(k,d)=>k in store?store[k]:d, set:(k,v)=>{store[k]=v}, groups:()=>groups, saveGroups(){}};
  const Q=new Function('DB','Date','window','IDB',src+';return QUEUE;')(DB,{now:()=>clock.t},{},{});
  const run=()=>{Q.admit(groups.filter(g=>!g.frozen).map(g=>({key:'group-'+g.groupId,kind:'group',groupId:g.groupId,dueAt:g.nextReviewAt,priority:1})));Q.freeze();};
  return {Q,clock,run,store};
}
const g=(id,left)=>({groupId:id,status:'active',nextReviewAt:NOW+left});
const three=()=>[g(1,-30*M),g(2,-20*M),g(3,-10*M)];
for(const [left,frozen] of [[10*M,false],[5*M+1000,false],[5*M,true],[5*M-1000,true],[3*M,true]])
  test(`qoldiq ${left/1000}s -> frozen=${frozen}`,()=>{const a=g(4,left), s=setup([...three(),a]); s.run(); assert.equal(!!a.frozen,frozen);});
test('kechikkan tekshiruv: 5:00 saqlanadi',()=>{
  const a=g(4,20*M), s=setup([...three(),a]); s.run();
  s.clock.t=NOW+40*M; s.run();
  assert.equal(a.frozen,true); assert.equal(a.frozenRemainingMs,5*M);
});
test('navbat to\u2018lmasdan oldin tugagan guruh muzlamaydi',()=>{
  const a=g(4,-40*M), s=setup([...three(),a]); s.run();
  assert.ok(!a.frozen); assert.equal(s.Q.ids.length,3); assert.equal(s.Q.ids[0],'group-4');
});
test('joy ochilsa saqlangan qoldiqdan davom etadi',()=>{
  const all=[...three(),g(4,5*M)], a=all[3], s=setup(all); s.run();
  all.splice(0,1); s.clock.t=NOW+60*M; s.run();
  assert.equal(a.frozen,false); assert.equal(a.nextReviewAt,s.clock.t+5*M);
});
test('1000 guruh: navbat 3 tadan oshmaydi',()=>{
  const all=Array.from({length:1000},(_,i)=>g(i+1,(i-500)*M)), s=setup(all); s.run();
  assert.deepEqual(s.Q.ids,['group-1','group-2','group-3']);
});
