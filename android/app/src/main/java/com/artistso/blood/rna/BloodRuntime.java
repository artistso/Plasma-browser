package com.artistso.blood.rna;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * RNA's package-only DNA executable bridge (API 28+). This is not a sandbox.
 * The caller must supply applicationInfo.nativeLibraryDir and a manifest from
 * the installed, trusted APK's assets, never from a writable or remote source.
 */
public final class BloodRuntime {
    private BloodRuntime() {}
    public static final String PROGRAM_FILE = "libblood_program.so";
    public static final String MANIFEST_ASSET = "blood/manifest.properties";
    private static final long MAX_PROGRAM_BYTES = 16L * 1024L * 1024L;
    private static final int MAX_MANIFEST_BYTES = 4096;
    private static final int MAX_OUTPUT_BYTES = 64 * 1024;
    private static final long TIMEOUT_MS = 15_000L;
    private static final Set<String> KEYS = new HashSet<>(Arrays.asList(
            "schema", "kind", "abi", "min_api", "file", "sha256", "compiler"));

    public static final class RejectedArtifact extends IOException {
        public RejectedArtifact(String message) { super(message); }
    }

    public static final class Artifact {
        public final File executable;
        public final String compiler;
        public final String sha256;
        public final int minApi;
        private Artifact(File executable, String compiler, String sha256, int minApi) {
            this.executable = executable;
            this.compiler = compiler;
            this.sha256 = sha256;
            this.minApi = minApi;
        }
    }

    public static Artifact verify(File nativeLibraryDir, InputStream trustedManifest,
                                  int sdkInt, String[] supportedAbis) throws IOException {
        Map<String, String> m = readManifest(trustedManifest);
        require("plasma-dna-artifact-v1".equals(m.get("schema")), "Unsupported artifact schema");
        require("android-pie".equals(m.get("kind")), "Artifact is not an Android PIE executable");
        require("arm64-v8a".equals(m.get("abi")), "Unsupported artifact ABI");
        require("28".equals(m.get("min_api")), "Unsupported v1 minimum API");
        require(sdkInt >= 28, "DNA artifact requires Android API 28 or later");
        require(supportedAbis != null && Arrays.asList(supportedAbis).contains("arm64-v8a"),
                "Device does not support arm64-v8a");
        require(PROGRAM_FILE.equals(m.get("file")), "Unexpected artifact filename");
        String sha = m.get("sha256");
        require(sha.matches("[0-9a-f]{64}"), "Expected lowercase SHA-256");
        String compiler = m.get("compiler");
        require("0.0.24".equals(compiler), "Unsupported compiler version for DNA v1");

        File dir = nativeLibraryDir.getCanonicalFile();
        File binary = new File(dir, PROGRAM_FILE);
        require(binary.equals(binary.getCanonicalFile()), "Artifact is not a direct native-library file");
        require(binary.isFile() && binary.canRead(), "Packaged native executable is absent or unreadable");
        require(binary.canExecute(), "Packaged native executable is not executable");
        require(binary.length() >= 64 && binary.length() <= MAX_PROGRAM_BYTES, "Invalid artifact size");
        require(sha.equals(sha256(binary)), "Artifact SHA-256 mismatch");
        verifyElf(binary);
        return new Artifact(binary, compiler, sha, 28);
    }

    private static Map<String, String> readManifest(InputStream stream) throws IOException {
        require(stream != null, "Trusted APK artifact manifest missing");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[512];
        for (int n; (n = stream.read(buffer)) != -1;) {
            if (bytes.size() + n > MAX_MANIFEST_BYTES) throw new RejectedArtifact("Manifest too large");
            bytes.write(buffer, 0, n);
        }
        final String raw;
        try {
            raw = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
        } catch (CharacterCodingException e) {
            throw new RejectedArtifact("Manifest is not strict UTF-8");
        }
        Map<String, String> out = new HashMap<>();
        for (String line : raw.split("\\r?\\n", -1)) {
            if (line.isEmpty()) continue;
            int sep = line.indexOf('=');
            require(sep > 0 && sep == line.lastIndexOf('='), "Malformed manifest line");
            String key = line.substring(0, sep);
            String value = line.substring(sep + 1);
            require(KEYS.contains(key) && !value.isEmpty() && !out.containsKey(key),
                    "Unknown, duplicate or empty manifest key");
            out.put(key, value);
        }
        require(out.keySet().equals(KEYS), "Missing artifact manifest fields");
        return out;
    }

    private static void verifyElf(File file) throws IOException {
        try (RandomAccessFile elf = new RandomAccessFile(file, "r")) {
            byte[] head = new byte[64];
            elf.readFully(head);
            ByteBuffer h = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
            require(head[0] == 0x7f && head[1] == 'E' && head[2] == 'L' && head[3] == 'F'
                    && head[4] == 2 && head[5] == 1 && head[6] == 1, "Expected little-endian ELF64");
            require(h.getShort(16) == 3 && h.getShort(18) == 183 && h.getInt(20) == 1,
                    "Expected AArch64 ET_DYN");
            long entry = h.getLong(24);
            long phoff = h.getLong(32);
            int phentsize = h.getShort(54) & 0xffff;
            int phnum = h.getShort(56) & 0xffff;
            require(entry > 0 && (h.getShort(52) & 0xffff) == 64 && phentsize == 56
                    && phnum > 0 && phnum <= 1024 && phoff >= 64 && phoff <= elf.length()
                    && ((long) phentsize * phnum) <= elf.length() - phoff, "Invalid ELF headers");

            int interpreters = 0;
            boolean executableEntry = false;
            byte[] ph = new byte[56];
            byte[] interpPath = "/system/bin/linker64".getBytes(StandardCharsets.US_ASCII);
            byte[] expected = Arrays.copyOf(interpPath, interpPath.length + 1);
            for (int i = 0; i < phnum; i++) {
                elf.seek(phoff + (long) i * phentsize);
                elf.readFully(ph);
                ByteBuffer p = ByteBuffer.wrap(ph).order(ByteOrder.LITTLE_ENDIAN);
                int type = p.getInt(0);
                int flags = p.getInt(4);
                long offset = p.getLong(8);
                long address = p.getLong(16);
                long fileSize = p.getLong(32);
                long memSize = p.getLong(40);
                // Every program header, even empty PT_NOTE/PT_NULL, stays within
                // the artifact. The signed Java subset rejects unrepresentable
                // unsigned values; subtraction avoids offset/size overflow.
                require(offset >= 0 && offset <= elf.length() && fileSize >= 0
                        && fileSize <= elf.length() - offset, "Invalid program segment file extent");
                if (type == 3) {
                    require(interpreters == 0 && fileSize == expected.length, "Invalid or duplicate PT_INTERP");
                    interpreters++;
                    byte[] interp = new byte[expected.length];
                    elf.seek(offset);
                    elf.readFully(interp);
                    require(Arrays.equals(interp, expected), "Not Android /system/bin/linker64");
                } else if (type == 1) {
                    // DNA v1 accepts signed-safe virtual addresses/memory sizes.
                    require(address >= 0 && memSize >= 0 && fileSize <= memSize,
                            "Invalid PT_LOAD extent");
                    // Entry must name executable file bytes, never zero-fill/BSS.
                    if ((flags & 1) != 0 && entry >= address
                            && entry - address < fileSize) executableEntry = true;
                }
            }
            require(interpreters == 1 && executableEntry, "Not a runnable Android PIE");
        }
    }

    private static String sha256(File file) throws IOException {
        final MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        byte[] buffer = new byte[8192];
        try (InputStream in = new FileInputStream(file)) {
            for (int n; (n = in.read(buffer)) != -1;) digest.update(buffer, 0, n);
        }
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest.digest()) {
            hex.append(Character.forDigit((b & 0xff) >>> 4, 16));
            hex.append(Character.forDigit(b & 0xf, 16));
        }
        return hex.toString();
    }

    private static void require(boolean condition, String message) throws RejectedArtifact {
        if (!condition) throw new RejectedArtifact(message);
    }

    public static final class RunResult {
        public final int exitCode;
        public final boolean timedOut;
        public final boolean outputTruncated;
        public final boolean outputIncomplete;
        public final boolean terminated;
        public final String output;
        RunResult(int code, boolean timeout, boolean truncated, boolean incomplete, boolean terminated, String output) {
            this.exitCode = code;
            this.timedOut = timeout;
            this.outputTruncated = truncated;
            this.outputIncomplete = incomplete;
            this.terminated = terminated;
            this.output = output;
        }
        public String diagnostic() {
            String status = timedOut ? "Timed out" : "Exit " + exitCode;
            if (!terminated) status += " (termination not confirmed)";
            if (outputTruncated) status += " (output capped)";
            if (outputIncomplete) status += " (output incomplete)";
            return status + "\n" + output;
        }
    }

    /**
     * Launch only the verified, preinstalled artifact. No shell, downloaded code,
     * user-selected path, or writable-directory executable.
     */
    public static RunResult runPackaged(Artifact artifact, File workDir)
            throws IOException, InterruptedException {
        require(artifact.executable.length() >= 64 && artifact.executable.length() <= MAX_PROGRAM_BYTES,
                "Artifact size changed after verification");
        require(artifact.sha256.equals(sha256(artifact.executable)), "Artifact changed after verification");
        return runCommand(Collections.singletonList(artifact.executable.getAbsolutePath()),
                workDir, TIMEOUT_MS, MAX_OUTPUT_BYTES);
    }

    /**
     * Compiler check is distinct from a DNA artifact. No compiler run: Android
     * blocks executing compiler outputs written into writable app directories.
     */
    public static RunResult checkSource(File nativeLibraryDir, File projectDir, File source)
            throws IOException, InterruptedException {
        File dir = nativeLibraryDir.getCanonicalFile();
        File compiler = new File(dir, "libblood.so");
        require(compiler.equals(compiler.getCanonicalFile()) && compiler.isFile()
                && compiler.canExecute(), "Packaged compiler libblood.so absent or not executable");
        File project = projectDir.getCanonicalFile();
        File expectedSource = new File(project, "main.blood");
        require(expectedSource.equals(source.getCanonicalFile()) && expectedSource.isFile(),
                "Expected main.blood in the local project");
        return runCommand(Arrays.asList(compiler.getAbsolutePath(), "check",
                expectedSource.getAbsolutePath()), project, TIMEOUT_MS, MAX_OUTPUT_BYTES);
    }

    // Package-private for host tests. Never expose arbitrary commands to UI/IPC.
    static RunResult runCommand(List<String> command, File workDir, long timeoutMs, int outputLimit)
            throws IOException, InterruptedException {
        if (timeoutMs <= 0 || outputLimit <= 0) throw new IllegalArgumentException("Invalid process limits");
        Process process = new ProcessBuilder(command).directory(workDir).redirectErrorStream(true).start();
        OutputCapture capture = new OutputCapture(process.getInputStream(), outputLimit);
        Thread reader = new Thread(capture, "blood-rna-output");
        reader.setDaemon(true);
        reader.start();
        boolean timeout = false;
        boolean terminated = false;
        int exit = -1;
        try {
            process.getOutputStream().close();
            timeout = !process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (timeout) {
                process.destroy();
                if (!process.waitFor(200, TimeUnit.MILLISECONDS)) process.destroyForcibly();
                terminated = process.waitFor(1000, TimeUnit.MILLISECONDS);
            } else {
                terminated = true;
                exit = process.exitValue();
            }
            if (terminated) reader.join(500);
            return capture.snapshot(exit, timeout, terminated, reader.isAlive());
        } finally {
            if (!terminated) process.destroyForcibly();
            // Reader is daemon and bounded; do not wait forever on a broken pipe/descendant.
            if (reader.isAlive()) reader.interrupt();
        }
    }

    private static final class OutputCapture implements Runnable {
        private final InputStream input;
        private final int limit;
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private boolean truncated;
        private boolean incomplete;
        OutputCapture(InputStream input, int limit) { this.input = input; this.limit = limit; }
        @Override public void run() {
            try (InputStream in = input) {
                byte[] buf = new byte[4096];
                for (int n; (n = in.read(buf)) != -1;) {
                    synchronized (this) {
                        int keep = Math.min(n, limit - bytes.size());
                        if (keep > 0) bytes.write(buf, 0, keep);
                        if (keep < n) truncated = true;
                    }
                }
            } catch (IOException e) {
                synchronized (this) { incomplete = true; }
            }
        }
        synchronized RunResult snapshot(int exit, boolean timeout, boolean terminated, boolean readerAlive) {
            return new RunResult(exit, timeout, truncated, incomplete || readerAlive, terminated,
                    new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        }
    }
}
