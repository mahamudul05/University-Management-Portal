package com.diu.portal;

/**
 * Non-Application bootstrap entrypoint required for reliable desktop launching
 * alongside JavaFX module/classpath distribution in packaged Windows builds.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Main.main(args);
    }
}
