// To'ldiriladigan guruh: birinchi takrorlash boshlanmaganlar.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const i=h.indexOf('  isOpen(g, now){'),j=h.indexOf('  reconcileSequentialUnlocks(groups){',i);
const S=new Function('return {'+h.slice(i,j)+'}')();
assert(h.includes('let openGroup = groups.find(g => SRS.isOpen(g, Date.now()));'));
const g=(o)=>({groupType:'custom',targetSize:15,wordIds:[1],intervalIndex:0,nextReviewAt:2000,...o});
assert(S.isOpen(g({status:'building'}),1000));
assert(S.isOpen(g({status:'active'}),1000));
assert(!S.isOpen(g({status:'active'}),3000));
assert(!S.isOpen(g({status:'active',reviewHistory:[{}]}),1000));
assert(!S.isOpen(g({status:'learning'}),1000));
console.log('PASS');
