package com.plasmabrowser.app.compiler;

import android.content.Context;
import android.os.Build;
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
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * One reviewed compiler candidate, one explicit --version command. This is not
 * a sandbox, an editor/runner, a dynamic library, or a compiler acceptance claim.
 */
public final class CompilerVersionProof {
    private CompilerVersionProof() {}
    static final String PACKAGE = "com.plasmabrowser.app.preview069";
    static final String FILE = "libblood_compiler.so";
    static final String ASSET = "blood-compiler/receipt.properties";
    static final long SIZE = 43_261_544L;
    static final String SHA = "06e8af92305215997b258593bc3aaa1e49263d726cea8b0314e2b7b2346eea8c";
    static final String RECEIPT =
            "schema=plasma-compiler-version-proof-v1\n" +
            "file=libblood_compiler.so\n" +
            "abi=arm64-v8a\n" +
            "min_api=28\n" +
            "size_bytes=43261544\n" +
            "sha256=06e8af92305215997b258593bc3aaa1e49263d726cea8b0314e2b7b2346eea8c\n" +
            "source=502d8667be1ac2c0f7a66bf3a992e948cf0c14f5\n" +
            "run=52445740658\n" +
            "artifact=18113856904\n" +
            "archive_sha256=5e432163381572765e92ebcb83b87a12283dc498037f348e2d4b9f920d3353e8\n" +
            "permitted_arg=--version\n" +
            "device_execution=not_attempted\n";
    private static final int OUTPUT_CAP = 4096;
    private static final long TIMEOUT_MS = 15_000;
    private static final Semaphore RUN_LOCK = new Semaphore(1);
    private static volatile boolean blockedAfterUnconfirmedTermination;
    private static final Pattern VERSION = Pattern.compile(
            "blood 0\\.0\\.24(?: \\(store vintage #[0-9a-f]{8,64}\\))?");

    static final class Rejected extends IOException {
        Rejected(String message) { super(message); }
    }

    private static void require(boolean value, String message) throws Rejected {
        if (!value) throw new Rejected(message);
    }

    public static boolean available(Context context) {
        if (!PACKAGE.equals(context.getPackageName()) || Build.VERSION.SDK_INT < 28
                || !Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a")) return false;
        try (InputStream in = context.getAssets().open(ASSET)) {
            return manifestMatches(in) && new File(context.getApplicationInfo().nativeLibraryDir, FILE).isFile();
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    /** Invoke only via an explicit user action, on a background thread. */
    public static String run(Context context) {
        if (!PACKAGE.equals(context.getPackageName())) return "NOT VERIFIED: preview compiler candidate unavailable.";
        if (blockedAfterUnconfirmedTermination) return "NOT VERIFIED: prior process termination unconfirmed; close Preview.";
        if (!RUN_LOCK.tryAcquire()) return "NOT VERIFIED: compiler proof already running.";
        File work = null;
        try (InputStream receipt = context.getAssets().open(ASSET)) {
            if (blockedAfterUnconfirmedTermination) return "NOT VERIFIED: prior process termination unconfirmed; close Preview.";
            File executable = verifyPackaged(new File(context.getApplicationInfo().nativeLibraryDir),
                    receipt, Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS);
            File base = context.getNoBackupFilesDir().getCanonicalFile();
            require(base.isDirectory(), "Private proof workspace unavailable");
            work = Files.createTempDirectory(base.toPath(), "blood-version-").toFile();
            require(base.equals(work.getCanonicalFile().getParentFile()), "Private proof workspace rejected");

            // No shell, PATH lookup, user arguments, source code, writable executable, or dlopen.
            ProcessBuilder builder = fixedBuilder(executable, work);
            long start = System.nanoTime();
            Process process = builder.start();
            final Receipt result;
            try {
                result = collect(process, TIMEOUT_MS, OUTPUT_CAP);
            } catch (IOException | InterruptedException | RuntimeException failure) {
                process.destroyForcibly();
                if (process.isAlive()) blockedAfterUnconfirmedTermination = true;
                throw failure;
            }
            long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (!result.terminated || result.incomplete) blockedAfterUnconfirmedTermination = true;
            String line = acceptedVersion(result);
            if (line != null)
                return "PASS compiler version proof\nExit 0\n" + line + "\nProcess wall time: " + elapsed
                        + " ms\nOnly --version ran; compiler check/build remain unverified.";
            return "NOT VERIFIED: " + result.status() + "\n" +
                    printable(result.stdout, executable.getParentFile(), work) + "\n" +
                    printable(result.stderr, executable.getParentFile(), work);
        } catch (Rejected e) {
            return "NOT VERIFIED: " + e.getMessage();
        } catch (InterruptedException e) {
            // collect() requests termination in its finally. Do not start a second
            // native candidate until a new app session if interruption made it uncertain.
            blockedAfterUnconfirmedTermination = true;
            Thread.currentThread().interrupt();
            return "NOT VERIFIED: compiler proof interrupted.";
        } catch (IOException | RuntimeException e) {
            return "NOT VERIFIED: exact compiler candidate could not be opened or started.";
        } finally {
            // Only our newly created, empty private test directory; no recursive deletion.
            if (work != null) {
                try { work.delete(); } catch (SecurityException ignored) { /* own empty temporary directory only */ }
            }
            RUN_LOCK.release();
        }
    }

    static ProcessBuilder fixedBuilder(File executable, File work) {
        ProcessBuilder builder = new ProcessBuilder(executable.getAbsolutePath(), "--version");
        builder.directory(work).redirectErrorStream(false);
        Map<String, String> environment = builder.environment();
        Map<String, String> inherited = new HashMap<>(environment);
        environment.clear();
        for (String key : Arrays.asList("ANDROID_ROOT", "ANDROID_DATA", "ANDROID_RUNTIME_ROOT",
                "ANDROID_I18N_ROOT", "ANDROID_TZDATA_ROOT")) {
            String value = inherited.get(key);
            if (value != null && value.startsWith("/")) environment.put(key, value);
        }
        String privatePath = work.getAbsolutePath();
        environment.put("PATH", "/system/bin");
        for (String key : Arrays.asList("HOME", "TMPDIR", "TMP", "TEMP", "XDG_CACHE_HOME", "XDG_CONFIG_HOME"))
            environment.put(key, privatePath);
        environment.put("LC_ALL", "C");
        environment.put("BLOOD_TOOLCHAIN", "local");
        environment.put("BLOOD_TOOLCHAIN_AUTO", "0");
        environment.put("BLOOD_CALLS", "off");
        return builder;
    }

    private static boolean manifestMatches(InputStream input) throws IOException {
        byte[] expected = RECEIPT.getBytes(StandardCharsets.US_ASCII);
        ByteArrayOutputStream raw = new ByteArrayOutputStream(expected.length);
        byte[] buf = new byte[512];
        for (int n; (n = input.read(buf)) != -1;) {
            if (n <= 0 || raw.size() + n > expected.length) return false;
            raw.write(buf, 0, n);
        }
        return MessageDigest.isEqual(expected, raw.toByteArray());
    }

    static File verifyPackaged(File nativeLibraryDir, InputStream receipt, int sdk, String[] abis)
            throws IOException {
        require(sdk >= 28 && abis != null && Arrays.asList(abis).contains("arm64-v8a"),
                "Requires Android API 28+ and ARM64");
        require(receipt != null && manifestMatches(receipt), "Exact packaged compiler receipt rejected");
        File dir = nativeLibraryDir.getCanonicalFile();
        File binary = new File(dir, FILE);
        require(binary.equals(binary.getCanonicalFile()) && binary.isFile() && binary.canRead() &&
                binary.canExecute(), "Packaged native compiler missing, aliased or nonexecutable");
        require(binary.length() == SIZE, "Compiler candidate size mismatch");
        require(SHA.equals(sha256(binary)), "Compiler candidate SHA-256 mismatch");
        verifyElf(binary);
        return binary;
    }

    private static String sha256(File file) throws IOException {
        final MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
        long total = 0;
        byte[] buffer = new byte[64 * 1024];
        try (InputStream in = new FileInputStream(file)) {
            for (int n; (n = in.read(buffer)) != -1;) {
                require(n > 0 && (total += n) <= SIZE, "Compiler candidate grew during verification");
                digest.update(buffer, 0, n);
            }
        }
        require(total == SIZE, "Compiler candidate size changed during verification");
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest.digest()) {
            hex.append(Character.forDigit((b & 255) >>> 4, 16));
            hex.append(Character.forDigit(b & 15, 16));
        }
        return hex.toString();
    }

    static void verifyElf(File file) throws IOException {
        try (RandomAccessFile elf = new RandomAccessFile(file, "r")) {
            require(elf.length() >= 64, "Truncated ELF");
            byte[] hdr = new byte[64];
            elf.readFully(hdr);
            ByteBuffer h = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN);
            require(hdr[0] == 0x7f && hdr[1] == 'E' && hdr[2] == 'L' && hdr[3] == 'F'
                    && hdr[4] == 2 && hdr[5] == 1 && hdr[6] == 1, "Expected little-endian ELF64");
            require(h.getShort(16) == 3 && h.getShort(18) == 183 && h.getInt(20) == 1,
                    "Expected AArch64 ET_DYN");
            long entry = h.getLong(24), phoff = h.getLong(32);
            int entsize = h.getShort(54) & 65535, count = h.getShort(56) & 65535;
            require(entry > 0 && (h.getShort(52) & 65535) == 64 && entsize == 56 &&
                    count > 0 && count <= 1024 && phoff >= 64 && phoff <= elf.length() &&
                    (long) count * entsize <= elf.length() - phoff, "Invalid ELF headers");
            int interpCount = 0;
            boolean runnable = false;
            byte[] ph = new byte[56];
            byte[] expected = "/system/bin/linker64\0".getBytes(StandardCharsets.US_ASCII);
            for (int i = 0; i < count; i++) {
                elf.seek(phoff + (long) i * entsize);
                elf.readFully(ph);
                ByteBuffer p = ByteBuffer.wrap(ph).order(ByteOrder.LITTLE_ENDIAN);
                int type = p.getInt(0), flags = p.getInt(4);
                long offset = p.getLong(8), addr = p.getLong(16), filesz = p.getLong(32),
                        memsz = p.getLong(40), align = p.getLong(48);
                require(offset >= 0 && offset <= elf.length() && filesz >= 0 &&
                        filesz <= elf.length() - offset, "Invalid ELF segment");
                if (type == 3) {
                    require(++interpCount == 1 && filesz == expected.length, "Bad PT_INTERP");
                    byte[] path = new byte[expected.length];
                    elf.seek(offset);
                    elf.readFully(path);
                    require(Arrays.equals(path, expected), "Not Android linker64");
                } else if (type == 1) {
                    require(addr >= 0 && memsz >= filesz && align >= 16384 &&
                            (align & (align - 1)) == 0 && offset % align == addr % align,
                            "Invalid PT_LOAD extent/alignment");
                    require((flags & 3) != 3, "Writable executable segment rejected");
                    if ((flags & 1) != 0 && entry >= addr && entry - addr < filesz) runnable = true;
                } else if (type == 0x6474e551) {
                    require((flags & 1) == 0, "Executable stack rejected");
                }
            }
            require(interpCount == 1 && runnable, "No Android interpreter/executable entry");
        }
    }

    static final class Receipt {
        final int exit;
        final boolean timeout, terminated, truncated, incomplete;
        final String stdout, stderr;
        Receipt(int exit, boolean timeout, boolean terminated, boolean truncated, boolean incomplete,
                String stdout, String stderr) {
            this.exit = exit; this.timeout = timeout; this.terminated = terminated;
            this.truncated = truncated; this.incomplete = incomplete;
            this.stdout = stdout; this.stderr = stderr;
        }
        String status() {
            return (timeout ? "Timed out" : "Exit " + exit) +
                    (terminated ? "" : " (termination unconfirmed)") +
                    (truncated ? " (output capped)" : "") +
                    (incomplete ? " (output incomplete/malformed)" : "") +
                    " (no accepted clean version line)";
        }
    }

    static String acceptedVersion(Receipt r) {
        if (r.exit != 0 || r.timeout || !r.terminated || r.truncated || r.incomplete ||
                !r.stderr.trim().isEmpty()) return null;
        String line = r.stdout.endsWith("\n") ? r.stdout.substring(0, r.stdout.length() - 1) : r.stdout;
        if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
        return VERSION.matcher(line).matches() ? line : null;
    }

    /** Package-private process capture; production only supplies fixedBuilder().start(). */
    static Receipt collect(Process process, long timeoutMs, int limit) throws InterruptedException, IOException {
        if (timeoutMs <= 0 || limit <= 0 || limit > OUTPUT_CAP)
            throw new IllegalArgumentException("Invalid process limits");
        Capture out = new Capture(process.getInputStream(), limit);
        Capture err = new Capture(process.getErrorStream(), limit);
        Thread stdout = new Thread(out, "blood-version-stdout");
        Thread stderr = new Thread(err, "blood-version-stderr");
        stdout.setDaemon(true); stderr.setDaemon(true);
        stdout.start(); stderr.start();
        boolean timedOut = false, terminated = false;
        int exit = -1;
        try {
            process.getOutputStream().close();
            timedOut = !process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (timedOut) {
                process.destroyForcibly();
                terminated = process.waitFor(750, TimeUnit.MILLISECONDS);
            } else {
                terminated = true;
                exit = process.exitValue();
            }
            // Bounded reader cleanup; never wait indefinitely on an inherited pipe.
            stdout.join(250); stderr.join(250);
            String outText = out.text(), errText = err.text();
            return new Receipt(exit, timedOut, terminated, out.truncated() || err.truncated(),
                    stdout.isAlive() || stderr.isAlive() || out.incomplete() || err.incomplete(),
                    outText, errText);
        } finally {
            if (!terminated) process.destroyForcibly();
            if (stdout.isAlive()) stdout.interrupt();
            if (stderr.isAlive()) stderr.interrupt();
        }
    }

    private static final class Capture implements Runnable {
        private final InputStream in;
        private final int limit;
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private boolean truncated, incomplete;
        Capture(InputStream in, int limit) { this.in = in; this.limit = limit; }
        @Override public void run() {
            try (InputStream stream = in) {
                byte[] buf = new byte[1024];
                for (int n; (n = stream.read(buf)) != -1;) {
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
        synchronized String text() {
            try {
                return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
            } catch (CharacterCodingException e) {
                incomplete = true;
                return "";
            }
        }
        synchronized boolean truncated() { return truncated; }
        synchronized boolean incomplete() { return incomplete; }
    }

    private static String printable(String value, File nativeDir, File workDir) {
        String text = value.replace(nativeDir.getAbsolutePath(), "<installed-native-dir>")
                .replace(workDir.getAbsolutePath(), "<private-proof-dir>");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length() && out.length() < OUTPUT_CAP; i++) {
            char c = text.charAt(i);
            out.append((c >= 32 && c <= 126) || c == '\n' || c == '\t' ? c : '?');
        }
        return out.toString();
    }
}
