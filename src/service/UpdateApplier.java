package service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateApplier {
    private static final long RELAUNCH_DELAY_MS = 2000;
    private static final String HELPER_CLASS = "service.UpdateApplier$Helper";
    private static final String HELPER_ENTRY = "service/UpdateApplier$Helper.class";

    public void restartWithNewJar(Path newJar) {
        try {
            Path currentJarPath = Paths.get(
                    UpdateApplier.class.getProtectionDomain()
                            .getCodeSource().getLocation().toURI()
            ).toAbsolutePath();
            schedule("update", currentJarPath, newJar.toAbsolutePath());
            System.exit(0);
        } catch (Exception e) {
            util.AppLogger.error("UpdateApplier: " + e.getMessage());
        }
    }

    /**
     * Schedules a relaunch of the running jar in a fresh process (language restart).
     * Exits the JVM on success, so this call never returns in that case.
     *
     * @return true if a relaunch was scheduled, false when not running from a jar (dev)
     */
    public static boolean relaunchApp() {
        try {
            Path jarPath = Paths.get(
                    UpdateApplier.class.getProtectionDomain()
                            .getCodeSource().getLocation().toURI()
            ).toAbsolutePath();
            if (!jarPath.getFileName().toString().endsWith(".jar")) {
                return false; // running from IDE/classes - caller keeps the manual-restart flow
            }
            schedule("relaunch", jarPath, null);
            System.exit(0);
            return true;
        } catch (Exception e) {
            util.AppLogger.error("UpdateApplier: relaunch failed - " + e.getMessage());
            return false;
        }
    }

    private static void schedule(String mode, Path currentJar, Path downloadedJar) throws IOException {
        String current = currentJar.toString();
        String downloaded = downloadedJar != null ? downloadedJar.toString() : "";
        if (bundledJavaw() != null) {
            startJavaHelper(mode, current, downloaded);
            return;
        }
        Path launcher = appLauncher(currentJar);
        if (launcher == null) throw new IOException("Could not locate app launcher");
        startScriptHelper(mode, current, downloaded, launcher.toString());
    }

    private static Path bundledJavaw() {
        Path javaw = Path.of(System.getProperty("java.home"), "bin", "javaw.exe");
        return Files.exists(javaw) ? javaw : null;
    }

    private static Path appLauncher(Path currentJar) throws IOException {
        Path appDir = currentJar.getParent();
        Path installDir = appDir == null ? null : appDir.getParent();
        if (installDir == null) return null;

        Path state = appDir.resolve(".jpackage.xml");
        if (Files.exists(state)) {
            Matcher matcher = Pattern.compile("<main-launcher>([^<]+)</main-launcher>")
                    .matcher(Files.readString(state));
            if (matcher.find()) {
                Path launcher = installDir.resolve(matcher.group(1).trim() + ".exe");
                if (Files.exists(launcher)) return launcher;
            }
        }
        try (var files = Files.list(installDir)) {
            return files.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".exe"))
                    .filter(p -> !p.getFileName().toString().toLowerCase().contains("unins"))
                    .findFirst().orElse(null);
        }
    }

    private static void startJavaHelper(String... args) throws IOException {
        Path helperDir = Files.createTempDirectory("jmt-helper-");
        Path classFile = helperDir.resolve(HELPER_ENTRY);
        Files.createDirectories(classFile.getParent());
        try (InputStream in = UpdateApplier.class.getResourceAsStream("/" + HELPER_ENTRY)) {
            if (in == null) throw new IOException("Helper class not found in jar");
            Files.copy(in, classFile);
        }
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "javaw.exe").toString());
        command.add("-cp");
        command.add(helperDir.toString());
        command.add(HELPER_CLASS);
        command.addAll(List.of(args));
        new ProcessBuilder(command).start();
    }

    private static void startScriptHelper(String mode, String current, String downloaded, String launcher)
            throws IOException {
        Path scriptPath = Files.createTempFile("jmt-update-", ".vbs");
        StringBuilder script = new StringBuilder()
                .append("current = WScript.Arguments(0)\r\n")
                .append("downloaded = WScript.Arguments(1)\r\n")
                .append("launcher = WScript.Arguments(2)\r\n")
                .append("mode = WScript.Arguments(3)\r\n")
                .append("WScript.Sleep ").append(RELAUNCH_DELAY_MS).append("\r\n")
                .append("Set fso = CreateObject(\"Scripting.FileSystemObject\")\r\n");
        if ("update".equals(mode)) {
            script.append("Do While fso.FileExists(current)\r\n")
                    .append("  On Error Resume Next\r\n")
                    .append("  fso.DeleteFile current, True\r\n")
                    .append("  On Error GoTo 0\r\n")
                    .append("  If fso.FileExists(current) Then WScript.Sleep 500\r\n")
                    .append("Loop\r\n")
                    .append("fso.MoveFile downloaded, current\r\n");
        }
        script.append("Set shell = CreateObject(\"WScript.Shell\")\r\n")
                .append("shell.Run \"\"\"\" & launcher & \"\"\"\", 1, False\r\n")
                .append("fso.DeleteFile WScript.ScriptFullName, True\r\n");
        Files.writeString(scriptPath, script);
        new ProcessBuilder("wscript.exe", "//B", scriptPath.toString(), current, downloaded, launcher, mode).start();
    }

    /** Performs the delayed jar swap or relaunch in a process without a console window. */
    public static final class Helper {
        private Helper() {}

        public static void main(String[] args) {
            try {
                Thread.sleep(RELAUNCH_DELAY_MS);
                if ("update".equals(args[0])) {
                    Path current = Path.of(args[1]);
                    Path downloaded = Path.of(args[2]);
                    while (Files.exists(current)) {
                        try {
                            Files.delete(current);
                        } catch (IOException e) {
                            Thread.sleep(500);
                        }
                    }
                    Files.move(downloaded, current, StandardCopyOption.REPLACE_EXISTING);
                    launchJar(current);
                } else if ("relaunch".equals(args[0])) {
                    launchJar(Path.of(args[1]));
                }
            } catch (Exception e) {
                System.err.println("Update helper: " + e.getMessage());
            } finally {
                cleanup();
            }
        }

        private static Path javawPath() {
            return Path.of(System.getProperty("java.home"), "bin", "javaw.exe");
        }

        private static void launchJar(Path jar) throws IOException {
            new ProcessBuilder(javawPath().toString(), "-jar", jar.toString()).start();
        }

        private static void cleanup() {
            try {
                Path dir = Path.of(System.getProperty("java.class.path"));
                Files.deleteIfExists(dir.resolve(HELPER_ENTRY));
                Files.deleteIfExists(dir.resolve("service"));
                Files.deleteIfExists(dir);
            } catch (Exception ignored) {
            }
        }
    }
}
