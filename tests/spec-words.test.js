const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const V=new Function(h.slice(h.indexOf('const WORDVIEW={'),h.indexOf('function renderWordBase('))+';return WORDVIEW')();
const w=[{en:'a',uz:'b',groupId:1,wrongCount:1},{en:'c',uz:'d',groupId:2}];
assert.strictEqual(V.filter(w,'','errors').length,1);
assert.strictEqual(V.filter(w,'c','2').length,1);
assert.strictEqual(V.parse('a = b',2),null);
assert.deepStrictEqual(V.parse('x = y',1),[['x','y']]);
console.log('PASS');
