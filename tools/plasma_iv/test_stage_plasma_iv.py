import hashlib
import json
import pathlib
import tempfile
import unittest
import zipfile
import stage_plasma_iv as s

class StageTest(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory()
        self.root=pathlib.Path(self.temp.name)
        self.pkg=self.root/'package'
        self.pkg.mkdir()
        data=b'synthetic artifact for staging unit tests only'
        (self.pkg/s.PROGRAM).write_bytes(data)
        self.digest=hashlib.sha256(data).hexdigest()
        props=dict(s.EXPECTED, sha256=self.digest)
        (self.pkg/'manifest.properties').write_text(''.join(f'{k}={v}\n' for k,v in props.items()))
        (self.pkg/'build-report.json').write_text(json.dumps(dict(sha256=self.digest,binary=s.PROGRAM,compiler_version='0.0.24',size_bytes=len(data),target='android-arm64',device_execution='not_attempted',host_tests='passed',cross_compilation='passed',elf_validation='passed')))
        (self.pkg/'LICENSE').write_text('MIT test fixture')
        (self.pkg/'NOTICE.md').write_text('test notice')
        (self.pkg/'licenses').mkdir()
        (self.pkg/'licenses'/'upstream.txt').write_text('upstream fixture')
    def tearDown(self):
        self.temp.cleanup()
    def test_stage_and_apk_bytes(self):
        dest=self.root/'stage'
        s.stage(self.pkg,dest)
        apk=self.root/'fixture.apk'
        with zipfile.ZipFile(apk,'w') as z:
            z.writestr('AndroidManifest.xml','fixture')
            for subtree, prefix in [('jniLibs','lib'),('assets','assets')]:
                for p in (dest/subtree).rglob('*'):
                    if p.is_file():
                        z.write(p, prefix+'/'+str(p.relative_to(dest/subtree)))
        s.verify_apk(apk,self.pkg)
        with zipfile.ZipFile(apk,'a') as z:
            z.writestr('lib/arm64-v8a/'+s.PROGRAM,b'tampered')
        with self.assertRaises(ValueError):
            s.verify_apk(apk,self.pkg)
    def test_tampered_binary(self):
        (self.pkg/s.PROGRAM).write_bytes(b'bad')
        with self.assertRaises(ValueError):
            s.stage(self.pkg,self.root/'stage')
    def test_duplicate_manifest(self):
        p=self.pkg/'manifest.properties'
        p.write_text(p.read_text()+'file=libevil.so\n')
        with self.assertRaises(ValueError): s.stage(self.pkg,self.root/'stage')
    def test_mismatched_report(self):
        p=self.pkg/'build-report.json'
        report=json.loads(p.read_text())
        report['device_execution']='passed'
        p.write_text(json.dumps(report))
        with self.assertRaises(ValueError): s.stage(self.pkg,self.root/'stage')

if __name__=='__main__': unittest.main()
