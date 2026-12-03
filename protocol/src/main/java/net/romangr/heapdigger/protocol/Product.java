package net.romangr.heapdigger.protocol;

/**
 * The product's user-visible names, in one place: the command, its environment variables, system properties and
 * files. Commands suggested to users and agents are built with {@link #cmd(String)}.
 */
public final class Product {

    /** The command (launcher) name. */
    public static final String NAME = "heapdigger";

    /** Prefix of every suggested command: {@code "heapdigger "}. */
    public static final String CMD = NAME + " ";

    public static final String ENV_HOME = "HEAPDIGGER_HOME";
    public static final String ENV_JAVA_OPTS = "HEAPDIGGER_JAVA_OPTS";
    public static final String ENV_CLIENT_OPTS = "HEAPDIGGER_CLIENT_OPTS";

    public static final String PROP_HOME = NAME + ".home";
    public static final String PROP_XMX = NAME + ".xmx";
    public static final String PROP_XMX_SOURCE = NAME + ".xmx.source";

    /** Home directory name under the user's home: {@code ~/.heapdigger}. */
    public static final String HOME_DIR = "." + NAME;

    /** Marker written into installed skill folders. */
    public static final String SKILL_MARKER = "." + NAME + "-skill.properties";

    /** Suffix of the marker written next to engine indexes; engine-mat keeps its own copy (it cannot depend on protocol). */
    public static final String INDEX_MARKER_SUFFIX = NAME + "-engine.properties";

    private Product() {
    }

    /** A suggested command line: {@code cmd("info s:1")} → {@code "heapdigger info s:1"}. */
    public static String cmd(String args) {
        return CMD + args;
    }
}
