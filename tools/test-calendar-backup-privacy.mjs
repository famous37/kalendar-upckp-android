// Run with node tools/test-calendar-backup-privacy.mjs (Python 3 parses Android XML).
import assert from 'node:assert/strict';
import {execFileSync} from 'node:child_process';
import {readFileSync} from 'node:fs';
import {showBackup} from '../docs/backup.mjs';

const android=new URL('../app/src/main/',import.meta.url);
// Check the resources actually referenced by the manifest. Missing sections default
// to including app data, and excluding "root" alone does not cover each domain.
execFileSync('python3',['-I','-c',`
from pathlib import Path
import xml.etree.ElementTree as ET

android = "{http://schemas.android.com/apk/res/android}"
app = ET.parse("AndroidManifest.xml").find("application")
assert app.get(android + "allowBackup") == "false"
assert app.get(android + "backupAgent") is None

def resource(attr, tag):
    ref = app.attrib[android + attr]
    assert ref.startswith("@xml/"), ref
    root = ET.parse(Path("res") / (ref[1:] + ".xml")).getroot()
    assert root.tag == tag, ref
    return root

def check_exclusions(section):
    domains = {"root", "file", "database", "sharedpref", "external",
               "device_root", "device_file", "device_database", "device_sharedpref"}
    for rule in section:
        assert rule.tag == "exclude" and rule.get("path") == ".", (section.tag, rule.attrib)
        domains.remove(rule.attrib["domain"])
    assert not domains, (section.tag, domains)

check_exclusions(resource("fullBackupContent", "full-backup-content"))
modern = resource("dataExtractionRules", "data-extraction-rules")
assert sorted(s.tag for s in modern) == ["cloud-backup", "device-transfer"]
for section in modern:
    check_exclusions(section)
`],{cwd:android,stdio:'inherit'});

const picker=readFileSync(new URL('java/com/shlemko/upckpcalendar/LocalBackup.java',android),'utf8');
assert.match(picker,/Intent\.ACTION_CREATE_DOCUMENT/);
assert.match(picker,/Intent\.ACTION_OPEN_DOCUMENT/);
assert.match(picker,/putExtra\(Intent\.EXTRA_LOCAL_ONLY,\s*true\)/);
assert.match(picker,/FLAG_SECURE/);
assert.doesNotMatch(picker,/Intent\.ACTION_SEND|takePersistableUriPermission/);

// Opening the sheet must not read records or trigger a download. Both warnings
// must precede the export action, while manual restore stays available.
for(const lang of ['uk','en']){
  const nodes=new Map();
  const root={querySelector(key){
    if(!nodes.has(key))nodes.set(key,{});
    return nodes.get(key);
  }};
  let html='';
  globalThis.document={querySelector:()=>root};
  try{
    showBackup({tr:(uk,en)=>lang==='uk'?uk:en,esc:x=>x,open:(_,body)=>{html=body}});
  }finally{delete globalThis.document}
  const save=html.indexOf('data-backup="export"');
  const warning=lang==='uk'?'Файл JSON не зашифровано':'The JSON file is not encrypted';
  assert.ok(save>0 && html.slice(0,save).includes(warning));
  assert.ok(html.slice(0,save).includes(lang==='uk'?'дані сайту':'site data'));
  assert.ok(picker.includes(warning));
  for(const action of ['export','select']){
    assert.equal(typeof root.querySelector('[data-backup="'+action+'"]').onclick,'function');
  }
}
console.log('System backup exclusions and local backup controls verified.');
