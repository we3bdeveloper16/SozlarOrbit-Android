const fs = require('fs');
const html = fs.readFileSync('app/src/main/assets/index.html','utf8');
const gradle = fs.readFileSync('app/build.gradle.kts','utf8');
for (const token of ['VERBFORMS','verbSets','saveVerbSets','V1/V2/V3','advPickVerb','verb_input','verb_preview','advVerb','vf_']) {
  if (html.includes(token)) throw new Error('Removed V1/V2/V3 code still present: ' + token);
}
if (!html.includes("TENSES.completeSets()")) throw new Error('Sentence/Tense practice was unexpectedly removed');
if (!html.includes("Android.persistAppState('so_verbsets','[]')")) throw new Error('Legacy V1/V2/V3 storage cleanup missing');
if (!gradle.includes('versionCode = 30') || !gradle.includes('versionName = "2.20.6"')) throw new Error('Android version not updated');
console.log('PASS: V1/V2/V3 engine, storage API, import UI, battle injection and stats removed; Sentence/Tense retained; old data cleanup and version updated');
