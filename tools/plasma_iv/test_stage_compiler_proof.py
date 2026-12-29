import pathlib
import struct
import tempfile
import unittest

from stage_compiler_proof import verify_elf, read_archive

def fixture():
    b = bytearray(512)
    b[:7] = b"\x7fELF\x02\x01\x01"
    struct.pack_into("<HHIQQ", b, 16, 3, 183, 1, 0x100, 64)
    struct.pack_into("<HHH", b, 52, 64, 56, 2)
    path = b"/system/bin/linker64\0"
    struct.pack_into("<IIQQQQQQ", b, 64, 3, 4, 176, 176, 176, len(path), len(path), 1)
    struct.pack_into("<IIQQQQQQ", b, 120, 1, 5, 0, 0, 0, 512, 512, 16384)
    b[176:176+len(path)] = path
    return b

class CompilerStagingTests(unittest.TestCase):
    def test_synthetic_valid_structural_elf(self):
        verify_elf(fixture())

    def test_wrong_machine(self):
        b = fixture()
        struct.pack_into("<H", b, 18, 62)
        with self.assertRaises(ValueError): verify_elf(b)

    def test_wrong_interpreter(self):
        b = fixture()
        b[177] = ord("x")
        with self.assertRaises(ValueError): verify_elf(b)

    def test_writable_executable_segment(self):
        b = fixture()
        struct.pack_into("<I", b, 124, 7)
        with self.assertRaises(ValueError): verify_elf(b)

    def test_bad_alignment(self):
        b = fixture()
        struct.pack_into("<Q", b, 168, 4096)
        with self.assertRaises(ValueError): verify_elf(b)

    def test_entry_outside_executable_bytes(self):
        b = fixture()
        struct.pack_into("<Q", b, 24, 1000)
        with self.assertRaises(ValueError): verify_elf(b)

    def test_unpinned_archive_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = pathlib.Path(tmp) / "not-approved.zip"
            p.write_bytes(b"synthetic")
            with self.assertRaises(ValueError): read_archive(p)
