import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {validBookList} from '../docs/octoechos.mjs';
for(const lang of ['uk','en']){
 const pack=JSON.parse(readFileSync((process.argv[2]||'docs/data')+'/octoechos-'+lang+'.json','utf8'));
 assert(validBookList(pack));
 assert(!validBookList(pack.slice(1)));
 const edited=structuredClone(pack);
 edited[0].groups[0][1][0][1]='';
 assert(!validBookList(edited));
 assert(!validBookList([...pack.slice(1),pack[1]]));
 assert(!validBookList([{...pack[0],source:'file:///bad'},...pack.slice(1)]));
}
console.log('Verified both offline Octoechos readers');
