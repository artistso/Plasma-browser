#!/usr/bin/env python3
"""Stage a locally built DNA proof into Plasma; verify identity after APK assembly.

No downloading or executing arbitrary user binaries. Inputs must be pinned DNA build outputs.
"""
import argparse
import hashlib
import json
import pathlib
import re
import shutil
import sys
import zipfile

PROGRAM = 'libblood_program.so'
EXPECTED = {
    'schema': 'plasma-dna-artifact-v1',
    'kind': 'android-pie',
    'abi': 'arm64-v8a',
    'min_api': '28',
    'file': PROGRAM,
    'compiler': '0.0.24',
}
MAX_BINARY = 16 * 1024 * 1024
MAX_MANIFEST = 4096

def read_bounded(p, cap):
    if p.is_symlink() or not p.is_file():
        raise ValueError(f'not a regular file: {p}')
    with p.open('rb') as fp:
        b = fp.read(cap + 1)
    if not b or len(b) > cap:
        raise ValueError(f'invalid size: {p.name}')
    return b

def manifest(raw):
    if not raw or len(raw) > MAX_MANIFEST:
        raise ValueError('invalid manifest size')
    result = {}
    for line in raw.decode('ascii').splitlines():
        if '=' not in line:
            raise ValueError('invalid manifest line')
        key, value = line.split('=', 1)
        if key in result:
            raise ValueError('duplicate manifest key')
        result[key] = value
    if set(result) != set(EXPECTED) | {'sha256'}:
        raise ValueError('unexpected manifest fields')
    if any(result[k] != v for k, v in EXPECTED.items()):
        raise ValueError('unsupported manifest')
    if not re.fullmatch('[a-f0-9]{64}', result['sha256']):
        raise ValueError('invalid SHA-256')
    return result

def stage(package, output):
    raw = read_bounded(package / 'manifest.properties', MAX_MANIFEST)
    props = manifest(raw)
    binary = read_bounded(package / PROGRAM, MAX_BINARY)
    if hashlib.sha256(binary).hexdigest() != props['sha256']:
        raise ValueError('DNA artifact digest mismatch')
    report = json.loads(read_bounded(package / 'build-report.json', 16 * 1024))
    required = {'sha256': props['sha256'], 'binary': PROGRAM, 'compiler_version': props['compiler'],
                'size_bytes': len(binary), 'target': 'android-arm64', 'device_execution': 'not_attempted',
                'host_tests':'passed','cross_compilation':'passed','elf_validation':'passed'}
    if any(report.get(key) != value for key, value in required.items()):
        raise ValueError('build report not consistent with verified proof')
    if output.exists() or output.is_symlink():
        raise ValueError('stage output must be a new directory')
    assets = output / 'assets' / 'blood'
    libs = output / 'jniLibs' / 'arm64-v8a'
    assets.mkdir(parents=True)
    libs.mkdir(parents=True)
    (assets/'manifest.properties').write_bytes(raw)
    (assets/'build-report.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
    (libs/PROGRAM).write_bytes(binary)
    (libs/PROGRAM).chmod(0o755)
    # License texts originate from the pinned DNA source/build, not a remote runtime.
    notices = assets/'notices'
    notices.mkdir()
    for name in ('LICENSE','NOTICE.md'):
        (notices/name).write_bytes(read_bounded(package/name, 256*1024))
    for child in (package/'licenses').rglob('*'):
        if child.is_symlink():
            raise ValueError('symlink in license tree')
        if child.is_file():
            target = notices/'upstream'/child.relative_to(package/'licenses')
            target.parent.mkdir(exist_ok=True, parents=True)
            target.write_bytes(read_bounded(child, 2*1024*1024))
    print('Staged pinned DNA artifact; SHA-256:', props['sha256'])

def verify_apk(apk, package):
    raw = read_bounded(package/'manifest.properties', MAX_MANIFEST)
    props = manifest(raw)
    binary = read_bounded(package/PROGRAM, MAX_BINARY)
    if hashlib.sha256(binary).hexdigest() != props['sha256']:
        raise ValueError('source artifact changed')
    with zipfile.ZipFile(apk) as z:
        if z.testzip() is not None:
            raise ValueError('invalid APK ZIP')
        names = z.namelist()
        for name in ('AndroidManifest.xml','assets/blood/manifest.properties',
                     'assets/blood/build-report.json','assets/blood/notices/LICENSE',
                     'assets/blood/notices/NOTICE.md','lib/arm64-v8a/'+PROGRAM):
            if names.count(name)!=1:
                raise ValueError(f'missing or duplicated APK entry {name}')
        if z.read('assets/blood/manifest.properties') != raw:
            raise ValueError('manifest changed during APK packaging')
        info = z.getinfo('lib/arm64-v8a/'+PROGRAM)
        if info.file_size != len(binary) or hashlib.sha256(z.read(info)).hexdigest() != props['sha256']:
            raise ValueError('APK stripped or altered the native executable')
        if not any(n.startswith('assets/blood/notices/upstream/') and not n.endswith('/') for n in names):
            raise ValueError('upstream notices missing')
    print('APK contains unchanged native program and upstream notices; device execution NOT verified.')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    subs = parser.add_subparsers(dest='command', required=True)
    a = subs.add_parser('stage')
    a.add_argument('package',type=pathlib.Path)
    a.add_argument('output',type=pathlib.Path)
    b = subs.add_parser('verify-apk')
    b.add_argument('apk',type=pathlib.Path)
    b.add_argument('package',type=pathlib.Path)
    args = parser.parse_args()
    try:
        if args.command == 'stage':
            stage(args.package,args.output)
        else:
            verify_apk(args.apk,args.package)
    except (ValueError, OSError, zipfile.BadZipFile) as exc:
        sys.exit(f'Plasma IV: {exc}')
