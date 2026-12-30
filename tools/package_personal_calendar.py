"""Replace only the test shelf in a verified personal test build, align, sign and verify.

Uses official Android SDK build tools. Supply a private *test* keystore and its
password via CALENDAR_TEST_PASSWORD. Do not use a store release certificate.
"""
import argparse
from hashlib import sha256
from pathlib import Path
from subprocess import check_output, run
from tempfile import TemporaryDirectory
from zipfile import ZipFile, ZIP_DEFLATED
import os
import re
from calendar_lives import SHELF, build, load, require, verify


def signature(path):
    return re.fullmatch(r'META-INF/(?:MANIFEST\.MF|[^/]+\.(?:SF|RSA|DSA|EC))', path, re.I)


def keep(path):
    return not signature(path) and not path.startswith('assets/' + SHELF)


def fingerprints(apk):
    with ZipFile(apk) as z:
        return {i.filename: (i.compress_type, sha256(z.read(i)).hexdigest())
                for i in z.infolist() if keep(i.filename)}


def manifest(tools, apk):
    details = check_output([tools / 'aapt', 'dump', 'badging', apk], text=True)
    require("package: name='com.shlemko.upckpcalendar.beta.personaltest' " in details, 'not the personal app')
    require("android.permission.INTERNET" not in details, 'personal APK requests network access')
    require('application-debuggable' in details, 'expected debug variant')
    return details.splitlines()[0]


def package(args):
    tools = args.tools.resolve()
    require(not args.output.exists(), 'output exists')
    require(os.environ.get('CALENDAR_TEST_PASSWORD'), 'missing password')
    require(sha256(args.sample.read_bytes()).hexdigest() == args.sha256.lower(), 'unexpected input APK')
    run([tools / 'apksigner', 'verify', args.sample], check=True)
    package_name = manifest(tools, args.sample)
    verify(args.sample, build(None)[0])
    full, report = build(load(args.archive), load(args.english))
    with TemporaryDirectory(dir=args.output.parent) as temp:
        unsigned, aligned, signed = [Path(temp) / (name + '.apk') for name in ['offline', 'aligned', 'signed']]
        with ZipFile(args.sample) as original, ZipFile(unsigned, 'w') as out:
            for info in original.infolist():
                if keep(info.filename):
                    data = original.read(info)
                    info.extra = b''
                    out.writestr(info, data)
            for path, data in full.items():
                out.writestr('assets/' + path, data, compress_type=ZIP_DEFLATED, compresslevel=9)
        run([tools / 'zipalign', '-P', '16', '4', unsigned, aligned], check=True)
        run([tools / 'apksigner', 'sign', '--ks', args.keystore, '--ks-key-alias', args.alias,
             '--ks-pass', 'env:CALENDAR_TEST_PASSWORD', '--v4-signing-enabled', 'false',
             '--out', signed, aligned], check=True)
        run([tools / 'apksigner', 'verify', '--verbose', '--print-certs', signed], check=True)
        run([tools / 'zipalign', '-c', '-P', '16', '4', signed], check=True)
        require(manifest(tools, signed) == package_name, 'package changed')
        verify(signed, full)
        require(fingerprints(args.sample) == fingerprints(signed), 'unexpected change outside shelf')
        signed.rename(args.output)
    print(package_name)
    print(report)
    print(sha256(args.output.read_bytes()).hexdigest(), args.output.name)


if __name__ == '__main__':
    cli = argparse.ArgumentParser(description=__doc__)
    for arg in ['sample', 'archive', 'english', 'tools', 'keystore', 'output']:
        cli.add_argument('--' + arg, type=Path, required=True)
    cli.add_argument('--sha256', required=True)
    cli.add_argument('--alias', required=True)
    package(cli.parse_args())
