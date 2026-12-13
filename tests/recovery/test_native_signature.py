"""Host tests for real bounded APK-v2 parsing and public-certificate identity pinning.
Synthetic blocks test extraction, not Android's cryptographic APK verification.
"""
import hashlib
import os
from pathlib import Path
import struct
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / 'TMessagesProj/jni/colorado'
def lp(value): return struct.pack('<I', len(value)) + value
CERT = b'certificate-for-parser-fixture-only'
def apk(cert=CERT, extra=b'', signers=1, comment=b''):
    signer = lp(lp(b'') + lp(lp(cert)) + lp(b'')) + lp(b'') + lp(b'')
    v2 = lp(b''.join(lp(signer) for _ in range(signers)))
    item = struct.pack('<I', 0x7109871a) + v2
    pairs = struct.pack('<Q', len(item)) + item + extra
    size = len(pairs) + 24
    block = struct.pack('<Q', size) + pairs + struct.pack('<Q', size) + b'APK Sig Block 42'
    prefix = b'PK\x03\x04fixture-content'
    central = prefix + block
    return central + struct.pack('<IHHHHIIH', 0x06054b50, 0, 0, 0, 0, 0, len(central), len(comment)) + comment

class NativeSignatureTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.temp = tempfile.TemporaryDirectory()
        cls.base = Path(cls.temp.name)
        (cls.base / 'kirax_native_identity.h').write_text('#define KIRAX_NATIVE_PACKAGE "test.fixture"\n#define KIRAX_NATIVE_SHA256 "' + hashlib.sha256(CERT).hexdigest().upper() + '"\n')
        harness = cls.base / 'main.cpp'
        harness.write_text('''#include "apk_certificate.hpp"
#include <fcntl.h>
#include <unistd.h>
#include <iostream>
int main(int argc,char**argv) {
 if(argc!=2) return 2;
 int fd=open(argv[1],O_RDONLY); if(fd<0) return 3;
 lseek(fd,3,SEEK_SET); auto c=colorado::read_certificate(fd);
 if(lseek(fd,0,SEEK_CUR)!=3) return 4;
 close(fd);
 std::cout << c.size() << " " << colorado::verify_apk(argv[1]);
}''')
        # Narrow JNI syntax check with a minimal networking collaborator, not an Android test.
        stub = cls.base / 'tgnet'
        stub.mkdir()
        (stub / 'ConnectionsManager.h').write_text('class ConnectionsManager {public: static ConnectionsManager &getInstance(int); void pauseNetwork();};')
        java_home = Path(os.environ.get('JAVA_HOME', '/usr/lib/jvm/jdk-11'))
        include = java_home / 'include'
        if not (include / 'jni.h').exists():
            java = Path(subprocess.check_output(['readlink', '-f', '/usr/bin/javac'], text=True).strip())
            include = java.parents[1] / 'include'
        subprocess.run(['g++', '-std=c++17', '-Wall', '-Wextra', '-Werror', '-I'+str(include), '-I'+str(include/'linux'), '-I'+str(cls.base), '-I'+str(ROOT/'TMessagesProj/jni'), '-c', str(ROOT/'TMessagesProj/jni/security/secure_validator.cpp'), '-o', str(cls.base/'validator.o')], check=True)
        obfuscation = cls.base / 'obfuscation.cpp'
        obfuscation.write_text('#include "security/skCrypter.hpp"\n#include <cstring>\nint main() {auto s=skCrypt("onUpdate"); if(std::strcmp(s.decrypt(),"onUpdate")) return 1; s.encrypt(); if(!s.isEncrypted()) return 2; if(std::strcmp(s.decrypt(),"onUpdate")) return 3; s.clear(); return s.get()[0]!=0;}')
        subprocess.run(['g++', '-std=c++17', '-I'+str(ROOT/'TMessagesProj/jni'), str(obfuscation), '-o', str(cls.base/'obfuscation')], check=True)
        subprocess.run([cls.base/'obfuscation'], check=True)
        cls.exe = cls.base / 'test'
        subprocess.run(['g++', '-std=c++17', '-Wall', '-Wextra', '-Werror', '-I'+str(SRC), '-I'+str(cls.base), str(harness), str(SRC/'apk_certificate.cpp'), str(SRC/'colorado.cpp'), '-lcrypto', '-o', str(cls.exe)], check=True)

    @classmethod
    def tearDownClass(cls): cls.temp.cleanup()
    def read(self, data):
        path = self.base / 'input.apk'
        path.write_bytes(data)
        output = subprocess.check_output([self.exe, path], timeout=3, text=True)
        return tuple(map(int, output.split()))
    def test_authorized_certificate(self): self.assertEqual(self.read(apk()), (len(CERT), 1))
    def test_wrong_signer_is_rejected(self): self.assertEqual(self.read(apk(b'other-cert')), (10, 0))
    def test_comment(self): self.assertEqual(self.read(apk(comment=b'APK comment')), (len(CERT), 1))
    def test_empty_certificate(self): self.assertEqual(self.read(apk(b'')), (0, 0))
    def test_multiple_signers_fail_closed(self): self.assertEqual(self.read(apk(signers=2)), (0, 0))
    def test_unknown_block_is_skipped(self):
        unknown = struct.pack('<QI', 7, 0x12345678) + b'abc'
        self.assertEqual(self.read(apk(extra=unknown)), (len(CERT), 1))
    def test_duplicate_v2_rejected(self):
        data=apk(); start=data.index(b'PK\x03\x04')+len(b'PK\x03\x04fixture-content')
        end=data.index(b'APK Sig Block 42')-8
        self.assertEqual(self.read(apk(extra=data[start+8:end])), (0, 0))
    def test_truncated_and_invalid(self):
        data=apk()
        for candidate in [b'', b'not an apk', data[:-1], data[:20], data.replace(b'APK Sig Block 42', b'APK Bad Block 42')]:
            with self.subTest(size=len(candidate)): self.assertEqual(self.read(candidate), (0, 0))
    def test_malformed_lengths(self):
        data=apk(); pos=len(b'PK\x03\x04fixture-content')
        for offset, width, value in [(pos,8,2**64-1),(pos+8,8,2**64-1),(pos+20,4,2**32-1)]:
            bad=bytearray(data);bad[offset:offset+width]=value.to_bytes(width,'little')
            with self.subTest(offset=offset):self.assertEqual(self.read(bad), (0,0))
    def test_no_v2(self):
        self.assertEqual(self.read(apk().replace(struct.pack('<I',0x7109871a),struct.pack('<I',0x12345678))), (0,0))

if __name__ == '__main__': unittest.main()
