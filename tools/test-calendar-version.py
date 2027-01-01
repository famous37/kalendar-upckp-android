"""Cross-check the development version and, on request, Gradle's APK metadata."""
import argparse
import json
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--apk-dir', type=Path)
args = parser.parse_args()
properties = (root/'calendar-next.properties').read_text().splitlines()
assert len(properties)==2
params = dict(line.split('=',1) for line in properties)
version = params['versionName']
code = int(params['versionCode'])
assert re.fullmatch(r'\d+\.\d+\.\d+-(?:alpha|beta|rc)\.\d+', version)
assert version != '4.3.0-alpha.2' and code > 43002
ui = (root/'docs/calendar.mjs').read_text()
assert ui.count("const PREVIEW_VERSION='"+version+"'")==1
# The current version must be used consistently in the public settings,
# About dialog and the iCalendar export, not only declared.
assert len(re.findall(r'\bPREVIEW_VERSION\b', ui)) == 4
assert "'PRODID:-//Calendar//' + PREVIEW_VERSION + '//EN'" in ui
assert "' · ' + PREVIEW_VERSION + '<br>" in ui
assert "aboutHtml(state.lang,PREVIEW_VERSION)" in ui
assert '4.3.0-alpha.2' not in ui
if args.apk_dir:
    metadata = json.loads((args.apk_dir/'output-metadata.json').read_text())
    assert metadata['applicationId']=='com.shlemko.upckpcalendar.beta.alpha15.personaltest'
    assert metadata['variantName']=='debug'
    apk, = metadata['elements']
    assert apk['versionName']==version and apk['versionCode']==code
    assert apk['outputFile']=='app-debug.apk' and (args.apk_dir/apk['outputFile']).is_file()
print(version)
