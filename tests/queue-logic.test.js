// Run: node tests/queue-logic.test.js
// Exercises the actual QUEUE object embedded in app/src/main/assets/index.html.
const fs = require('fs');
const vm = require('vm');
const assert = require('assert');
const html = fs.readFileSync(require('path').join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const start = html.indexOf('const QUEUE={');
const end = html.indexOf('const clockLeft=', start);
assert(start >= 0 && end > start, 'QUEUE implementation must exist in index.html');

let groups = [];
let savedQueue = [];
const DB = {
  get: (key, fallback) => key === 'so_queue' ? savedQueue : fallback,
  set: (key, value) => { if (key === 'so_queue') savedQueue = [...value]; },
  groups: () => groups,
  saveGroups: value => { groups = value.map(x => ({ ...x })); }
};
const context = { DB, Date, Math, console };
vm.createContext(context);
vm.runInContext(html.slice(start, end) + '\nglobalThis.queueUnderTest = QUEUE;', context);
const Q = context.queueUnderTest;
const now = Date.now();
const group = (id, due, extra = {}) => ({ groupId:id, status:'active', nextReviewAt:due, ...extra });
const candidate = (id, due, extra = {}) => ({ key:`group-${id}`, kind:'group', groupId:id, dueAt:due, ...extra });
const reset = (list, prior = []) => {
  groups = list.map(x => ({...x})); savedQueue = [...prior]; Q.ids=[]; Q.all=[];
};
const close = (a,b,tol=1200) => assert(Math.abs(a-b) <= tol, `${a} not within ${tol} of ${b}`);

// 1. Capacity and oldest-expired-first admission.
reset([group(1,now-30000),group(2,now-20000),group(3,now-10000),group(4,now-5000)]);
Q.admit([candidate(1,now-30000),candidate(2,now-20000),candidate(3,now-10000),candidate(4,now-5000)]);
assert.deepStrictEqual(Q.ids, ['group-1','group-2','group-3']);
assert.strictEqual(Q.ids.length, 3);

// 2. Existing queue order is stable; new expired group appends in due-time order.
reset([], ['group-3','group-1']);
Q.admit([candidate(1,now-30000),candidate(2,now-20000),candidate(3,now-10000)]);
assert.deepStrictEqual(Q.ids, ['group-3','group-1','group-2']);

// 3. Future groups are alarm candidates only, never actual queue members.
reset([group(1,now+60000),group(2,now+120000)]);
const future = Q.admit([candidate(1,now+60000),candidate(2,now+120000)]);
assert.strictEqual(Q.ids.length, 0);
assert.strictEqual(future.length, 2);
assert.strictEqual(Q.ids.includes('group-1'), false);

// 4. 5:01 remains active; 5:00 freezes at the exact remaining time.
reset([group(1,now-1),group(2,now-1),group(3,now-1),group(4,now+301000)]);
Q.admit([candidate(1,now-1),candidate(2,now-1),candidate(3,now-1),candidate(4,now+301000)]);
Q.freeze();
assert.notStrictEqual(groups.find(x=>x.groupId===4).frozen, true);
groups.find(x=>x.groupId===4).nextReviewAt = Date.now()+300000;
Q.freeze();
const atFive = groups.find(x=>x.groupId===4);
assert.strictEqual(atFive.frozen, true);
close(atFive.frozenRemainingMs, 300000);

// 5. If queue fills while only 3 minutes remain, preserve 3 minutes (do not reset to 5).
reset([group(1,now-1),group(2,now-1),group(3,now-1),group(4,now+180000)]);
Q.admit([candidate(1,now-1),candidate(2,now-1),candidate(3,now-1),candidate(4,now+180000)]);
Q.freeze();
assert.strictEqual(groups.find(x=>x.groupId===4).frozen, true);
close(groups.find(x=>x.groupId===4).frozenRemainingMs, 180000);

// 6. Expired groups stay EXPIRED_WAITING (not frozen) and retain original due time.
reset([group(1,now-30000),group(2,now-20000),group(3,now-10000),group(4,now-5000)]);
Q.admit([candidate(1,now-30000),candidate(2,now-20000),candidate(3,now-10000),candidate(4,now-5000)]);
Q.freeze();
const expired = groups.find(x=>x.groupId===4);
assert.notStrictEqual(expired.frozen, true);
assert.strictEqual(expired.expiredAt, expired.nextReviewAt);

// 7. A freed slot resumes a frozen group from its saved remaining time.
reset([group(1,now-1),group(2,now-1),group(3,now-1),group(4,now+180000,{frozen:true,frozenRemainingMs:180000,frozenAt:now})],
  ['group-1','group-2','group-3']);
Q.admit([candidate(1,now-1),candidate(2,now-1),candidate(3,now-1),candidate(4,now+180000,{frozen:true})]);
Q.ids = ['group-1','group-2']; // one slot becomes available
Q.freeze();
const resumed = groups.find(x=>x.groupId===4);
assert.strictEqual(resumed.frozen, false);
close(resumed.nextReviewAt, Date.now()+180000);

console.log('PASS 7: capacity, order, future exclusion, 5-minute boundary, exact freeze, expired wait, resume');
