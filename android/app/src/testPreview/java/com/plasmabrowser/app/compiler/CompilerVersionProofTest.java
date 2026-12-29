package com.plasmabrowser.app.compiler;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import static org.junit.Assert.*;

public class CompilerVersionProofTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    private File stage() {
        String path = System.getProperty("plasmaCompilerStage");
        assertNotNull("CI must supply the exact staged compiler", path);
        return new File(path);
    }

    private ByteArrayInputStream receipt() {
        return new ByteArrayInputStream(CompilerVersionProof.RECEIPT.getBytes(StandardCharsets.US_ASCII));
    }

    private CompilerVersionProof.Receipt result(int exit, boolean timeout, boolean terminated,
            boolean truncated, boolean incomplete, String stdout, String stderr) {
        return new CompilerVersionProof.Receipt(exit, timeout, terminated, truncated, incomplete, stdout, stderr);
    }

    @Test public void exactStagedCandidatePassesAndroidArtifactVerificationWithoutExecution() throws Exception {
        File root = stage();
        try (FileInputStream proof = new FileInputStream(new File(root, "assets/" + CompilerVersionProof.ASSET))) {
            File f = CompilerVersionProof.verifyPackaged(new File(root, "jniLibs/arm64-v8a"), proof,
                    29, new String[]{"arm64-v8a"});
            assertEquals(CompilerVersionProof.SIZE, f.length());
            assertEquals(CompilerVersionProof.FILE, f.getName());
        }
    }

    @Test public void wrongAbiApiAndReceiptRejected() throws Exception {
        File dir = temp.newFolder();
        for (int sdk : new int[]{27, 29}) {
            try {
                CompilerVersionProof.verifyPackaged(dir, receipt(), sdk, new String[]{"x86_64"});
                fail("unsupported runtime accepted");
            } catch (CompilerVersionProof.Rejected expected) {}
        }
        try {
            CompilerVersionProof.verifyPackaged(dir, new ByteArrayInputStream("forged".getBytes(StandardCharsets.US_ASCII)),
                    29, new String[]{"arm64-v8a"});
            fail("forged receipt accepted");
        } catch (CompilerVersionProof.Rejected expected) {}
    }

    @Test public void writableOrIncorrectCandidateRejected() throws Exception {
        File dir = temp.newFolder();
        File fake = new File(dir, CompilerVersionProof.FILE);
        Files.write(fake.toPath(), new byte[64]);
        assertTrue(fake.setExecutable(true));
        try {
            CompilerVersionProof.verifyPackaged(dir, receipt(), 29, new String[]{"arm64-v8a"});
            fail("wrong-size candidate accepted");
        } catch (CompilerVersionProof.Rejected expected) {}
    }

    @Test public void candidateSymlinkRejectedEvenIfTargetIsPinned() throws Exception {
        File dir = temp.newFolder();
        File exact = new File(stage(), "jniLibs/arm64-v8a/" + CompilerVersionProof.FILE);
        Files.createSymbolicLink(new File(dir, CompilerVersionProof.FILE).toPath(), exact.toPath());
        try {
            CompilerVersionProof.verifyPackaged(dir, receipt(), 29, new String[]{"arm64-v8a"});
            fail("aliased candidate accepted");
        } catch (CompilerVersionProof.Rejected expected) {}
    }

    @Test public void fixedCommandAndPrivateEnvironment() throws Exception {
        File work = temp.newFolder(), exe = new File("/data/app/synthetic/lib/arm64/libblood_compiler.so");
        ProcessBuilder b = CompilerVersionProof.fixedBuilder(exe, work);
        assertEquals(Arrays.asList(exe.getAbsolutePath(), "--version"), b.command());
        assertEquals(work, b.directory());
        Map<String,String> env = b.environment();
        assertEquals(work.getAbsolutePath(), env.get("HOME"));
        assertEquals(work.getAbsolutePath(), env.get("TMPDIR"));
        assertEquals("0", env.get("BLOOD_TOOLCHAIN_AUTO"));
        assertEquals("local", env.get("BLOOD_TOOLCHAIN"));
        assertEquals("off", env.get("BLOOD_CALLS"));
        for (String key : env.keySet()) {
            assertFalse(key.startsWith("LD_") || key.startsWith("DYLD_"));
            if (key.startsWith("BLOOD_")) assertTrue(Arrays.asList("BLOOD_TOOLCHAIN_AUTO",
                    "BLOOD_TOOLCHAIN", "BLOOD_CALLS").contains(key));
        }
    }

    @Test public void onlyCleanExactVersionLineAccepted() {
        assertEquals("blood 0.0.24", CompilerVersionProof.acceptedVersion(result(0,false,true,false,false,"blood 0.0.24\n","")));
        assertEquals("blood 0.0.24 (store vintage #e480e909)",
                CompilerVersionProof.acceptedVersion(result(0,false,true,false,false,"blood 0.0.24 (store vintage #e480e909)\n","")));
        for (String invalid : Arrays.asList("blood 0.0.25\n", "error blood 0.0.24", "blood 0.0.24\nextra", "blood 0.0.24\n\n"))
            assertNull(CompilerVersionProof.acceptedVersion(result(0,false,true,false,false,invalid,"")));
        assertNull(CompilerVersionProof.acceptedVersion(result(1,false,true,false,false,"blood 0.0.24","")));
        assertNull(CompilerVersionProof.acceptedVersion(result(0,false,true,false,false,"blood 0.0.24","error")));
        assertNull(CompilerVersionProof.acceptedVersion(result(0,false,true,true,false,"blood 0.0.24","")));
        assertNull(CompilerVersionProof.acceptedVersion(result(0,false,true,false,true,"blood 0.0.24","")));
        assertNull(CompilerVersionProof.acceptedVersion(result(0,true,true,false,false,"blood 0.0.24","")));
        assertNull(CompilerVersionProof.acceptedVersion(result(0,false,false,false,false,"blood 0.0.24","")));
    }

    @Test public void realHostSyntheticSubprocessOutputCapture() throws Exception {
        // Host-only test fixture; production command contains no shell or caller-supplied arguments.
        Process p = new ProcessBuilder("/bin/sh", "-c", "printf 'blood 0.0.24\\n'").start();
        CompilerVersionProof.Receipt r = CompilerVersionProof.collect(p, 1000, 4096);
        assertEquals("blood 0.0.24", CompilerVersionProof.acceptedVersion(r));
    }

    @Test public void realHostOutputCapAndMalformedUtf8FailClosed() throws Exception {
        Process p = new ProcessBuilder("/bin/sh", "-c", "printf '12345678901234567890'").start();
        CompilerVersionProof.Receipt r = CompilerVersionProof.collect(p, 1000, 8);
        assertTrue(r.truncated);
        assertEquals(8, r.stdout.length());
        assertNull(CompilerVersionProof.acceptedVersion(r));
        Process malformed = new ProcessBuilder("/bin/sh", "-c", "printf '\\377'").start();
        CompilerVersionProof.Receipt m = CompilerVersionProof.collect(malformed, 1000, 4096);
        assertTrue(m.incomplete);
        assertNull(CompilerVersionProof.acceptedVersion(m));
    }

    @Test public void realHostTimeoutTerminatesSyntheticProcess() throws Exception {
        Process p = new ProcessBuilder("/bin/sleep", "5").start();
        CompilerVersionProof.Receipt r = CompilerVersionProof.collect(p, 50, 128);
        assertTrue(r.timeout);
        assertTrue(r.terminated);
        assertFalse(p.isAlive());
        assertNull(CompilerVersionProof.acceptedVersion(r));
    }
}
