package net.romangr.heapdigger.protocol;

import java.nio.file.Path;

/**
 * Locations under the home directory ({@code $HEAPDIGGER_HOME}, default {@code ~/.heapdigger}).
 */
public record HomePaths(Path home) {

    public static HomePaths fromEnvironment() {
        String env = System.getenv(Product.ENV_HOME);
        String prop = System.getProperty(Product.PROP_HOME);
        Path home = prop != null ? Path.of(prop) : env != null ? Path.of(env) : Path.of(System.getProperty("user.home"), Product.HOME_DIR);
        return new HomePaths(home.toAbsolutePath());
    }

    /** Unix socket paths are limited to ~104 bytes (macOS); long homes get a socket in the temp directory. */
    public Path socket() {
        Path p = home.resolve("daemon.sock");
        if (p.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 100) {
            return p;
        }
        String id = Integer.toHexString(home.toString().hashCode());
        return Path.of(System.getProperty("java.io.tmpdir"), Product.NAME + "-" + id + ".sock");
    }

    /** Written by the running daemon: pid, JVM options, -Xmx and its source. */
    public Path daemonInfo() {
        return home.resolve("daemon.json");
    }

    public Path daemonLog() {
        return home.resolve("daemon.log");
    }

    public Path config() {
        return home.resolve("config.properties");
    }

    /** Central index directory (used when the dump's directory is not writable, or when configured). */
    public Path indexRoot() {
        return home.resolve("index");
    }
}
