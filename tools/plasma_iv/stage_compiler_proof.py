#!/usr/bin/env python3
"""Package only the exact reviewed Blood Android cross-link artifact; never execute it on CI."""
import argparse
import hashlib
import pathlib
import stat
import struct
import sys
import zipfile

ZIP_SIZE = 23646776
ZIP_SHA = "5e432163381572765e92ebcb83b87a12283dc498037f348e2d4b9f920d3353e8"
INPUT_NAME = "blood-android-arm64-candidate"
OUTPUT_NAME = "libblood_compiler.so"
PINS = {
    INPUT_NAME: (43261544, "06e8af92305215997b258593bc3aaa1e49263d726cea8b0314e2b7b2346eea8c"),
    "LICENSE": (1064, "b1fe69afe2f6fe0884efc8936dab69bbdf3a319b3828a965ee1304fbd6a60021"),
    "THIRD-PARTY-NOTICES.md": (26387, "cd28d853c550438c5d757680e8db4dc43f82980d161c6e20ef9489913110eaab"),
    "UNICODE-LICENSE.txt": (1995, "e7a93b009565cfce55919a381437ac4db883e9da2126fa28b91d12732bc53d96"),
    "status.txt": (464, "5ba44da9f2b24473d9c8c0c5101ad0f5f876959150957fc105295799bc246345"),
    "elf.txt": (4849, "9b1ec9e6beadabe7b1fea9649e76c6847c8d819dce4310e9df423383385e55c2"),
    "dyn-syms.txt": (11968, "4507277f7a66f830fddd15a1df4cb721d1f1223acb419f3afca64e8bf477b276"),
}
NOTICES = ("LICENSE", "THIRD-PARTY-NOTICES.md", "UNICODE-LICENSE.txt")
RECEIPT = b"""schema=plasma-compiler-version-proof-v1
file=libblood_compiler.so
abi=arm64-v8a
min_api=28
size_bytes=43261544
sha256=06e8af92305215997b258593bc3aaa1e49263d726cea8b0314e2b7b2346eea8c
source=502d8667be1ac2c0f7a66bf3a992e948cf0c14f5
run=52445740658
artifact=18113856904
archive_sha256=5e432163381572765e92ebcb83b87a12283dc498037f348e2d4b9f920d3353e8
permitted_arg=--version
device_execution=not_attempted
"""

def require(ok, message):
    if not ok:
        raise ValueError(message)

def sha(data):
    return hashlib.sha256(data).hexdigest()

def verify_elf(data):
    require(len(data) >= 64 and data[:7] == b"\x7fELF\x02\x01\x01", "not ELF64 little-endian")
    typ, machine, version, entry, phoff = struct.unpack_from("<HHIQQ", data, 16)
    ehsize, entsize, count = struct.unpack_from("<HHH", data, 52)
    require((typ, machine, version, ehsize, entsize) == (3, 183, 1, 64, 56), "not AArch64 PIE")
    require(entry > 0 and 0 < count <= 1024 and 64 <= phoff <= len(data) and
            count * entsize <= len(data) - phoff, "invalid program headers")
    interps = 0
    executable_entry = False
    for i in range(count):
        pt, flags, off, addr, _, filesz, memsz, align = struct.unpack_from("<IIQQQQQQ", data, phoff+i*entsize)
        require(off <= len(data) and filesz <= len(data)-off, "segment outside artifact")
        if pt == 3:
            interps += 1
            require(data[off:off+filesz] == b"/system/bin/linker64\0", "wrong Android interpreter")
        elif pt == 1:
            require(filesz <= memsz and align >= 16384 and align & (align-1) == 0 and
                    off % align == addr % align, "invalid PT_LOAD or page alignment")
            require(flags & 3 != 3, "writable executable segment")
            executable_entry |= bool(flags & 1 and addr <= entry and entry-addr < filesz)
        elif pt == 0x6474E551:
            require(not flags & 1, "executable stack")
    require(interps == 1 and executable_entry, "missing interpreter or executable entry")

def read_archive(path):
    require(path.is_file() and not path.is_symlink() and path.stat().st_size == ZIP_SIZE,
            "expected exact compiler artifact ZIP size")
    raw = path.read_bytes()
    require(len(raw) == ZIP_SIZE and sha(raw) == ZIP_SHA, "compiler artifact ZIP SHA-256 mismatch")
    import io
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        names = z.namelist()
        require(len(names) == len(PINS) and set(names) == set(PINS), "unexpected or duplicate ZIP roots")
        data = {}
        for name, (size, digest) in PINS.items():
            item = z.getinfo(name)
            require(not item.is_dir() and not stat.S_ISLNK(item.external_attr >> 16) and item.file_size == size,
                    "wrong artifact member type/size: " + name)
            member = z.read(item)
            require(len(member) == size and sha(member) == digest, "wrong member SHA-256: " + name)
            data[name] = member
    verify_elf(data[INPUT_NAME])
    return data

def stage(archive, output):
    data = read_archive(archive)
    require(not output.exists() and not output.is_symlink(), "stage output must be new")
    libs = output / "jniLibs" / "arm64-v8a"
    assets = output / "assets" / "blood-compiler"
    notices = assets / "notices"
    libs.mkdir(parents=True)
    notices.mkdir(parents=True)
    binary = libs / OUTPUT_NAME
    binary.write_bytes(data[INPUT_NAME])
    binary.chmod(0o755)
    (assets / "receipt.properties").write_bytes(RECEIPT)
    for name in NOTICES:
        (notices / name).write_bytes(data[name])
    print("Staged exact Blood candidate; 43261544 bytes; device execution NOT_ATTEMPTED.")

def verify_apk(apk, archive):
    data = read_archive(archive)
    expected = {
        "lib/arm64-v8a/" + OUTPUT_NAME: data[INPUT_NAME],
        "assets/blood-compiler/receipt.properties": RECEIPT,
        **{"assets/blood-compiler/notices/" + name: data[name] for name in NOTICES},
    }
    with zipfile.ZipFile(apk) as z:
        require(z.testzip() is None, "invalid APK")
        for name, value in expected.items():
            require(z.namelist().count(name) == 1 and z.getinfo(name).file_size == len(value)
                    and sha(z.read(name)) == sha(value), "missing/changed APK entry: " + name)
    print("Exact compiler ELF and all three notices packaged unchanged. Device execution NOT_RUN.")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    cmd = parser.add_subparsers(dest="command", required=True)
    p = cmd.add_parser("stage")
    p.add_argument("archive", type=pathlib.Path)
    p.add_argument("output", type=pathlib.Path)
    p = cmd.add_parser("verify-apk")
    p.add_argument("apk", type=pathlib.Path)
    p.add_argument("archive", type=pathlib.Path)
    args = parser.parse_args()
    try:
        if args.command == "stage":
            stage(args.archive, args.output)
        else:
            verify_apk(args.apk, args.archive)
    except (ValueError, OSError, zipfile.BadZipFile) as exc:
        sys.exit("Compiler proof: " + str(exc))
