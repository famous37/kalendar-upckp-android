"""Inspect the *packaged* personal debug manifest, not a release or source approximation."""
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

A = "{http://schemas.android.com/apk/res/android}"
PKG = "com.shlemko.upckpcalendar.beta.personaltest"
LAUNCHER = "com.shlemko.upckpcalendar.MainActivity"
FORBIDDEN = {
    "android.permission.SCHEDULE_EXACT_ALARM", "android.permission.USE_EXACT_ALARM",
    "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.MANAGE_EXTERNAL_STORAGE",
    "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE",
    "com.google.android.gms.permission.AD_ID",
}

def audit(xml):
    manifest = ET.fromstring(xml)
    app = manifest.find("application")
    sdk = manifest.find("uses-sdk")
    if app is None or sdk is None:
        raise ValueError("Missing application/SDK in the packaged manifest")
    errors = []
    package = manifest.get("package")
    if (package != PKG or app.get(A+"debuggable") != "true" or
            manifest.get(A+"versionCode") != "42040" or manifest.get(A+"versionName") != "4.2.4-personal"):
        errors.append("Not the expected isolated 4.2.4-personal debug package")
    if (sdk.get(A+"minSdkVersion"), sdk.get(A+"targetSdkVersion")) != ("24", "36"):
        errors.append("Unexpected SDK range")
    for attr in ("usesCleartextTraffic", "allowBackup"):
        if app.get(A+attr) != "false":
            errors.append(attr+" must be explicitly false")
    permissions = sorted({node.get(A+"name") for node in manifest
                          if node.tag in ("uses-permission", "uses-permission-sdk-23")})
    errors += ["Unexpected permission: "+p for p in sorted(FORBIDDEN.intersection(permissions))]
    components = []
    for node in app:
        if node.tag not in ("activity", "activity-alias", "service", "provider", "receiver"):
            continue
        name = node.get(A+"name")
        permission = node.get(A+"permission") or app.get(A+"permission")
        exported = node.get(A+"exported")
        if exported is None and node.find("intent-filter") is not None:
            errors.append("Implicit export with intent filter: "+name)
        if exported == "true" and name != LAUNCHER and not permission:
            errors.append("Review unguarded exported component: "+name)
        components.append({"kind": node.tag, "name": name, "exported": exported, "permission": permission})
    if not any(c["kind"] == "activity" and c["name"] == LAUNCHER and c["exported"] == "true"
               for c in components):
        errors.append("No expected launcher")
    return {"package": package, "permissions": permissions, "components": components, "errors": errors}

if __name__ == "__main__":
    result = audit(Path(sys.argv[1]).read_bytes())
    print(json.dumps(result, indent=2))
    if result["errors"]:
        raise SystemExit(1)
