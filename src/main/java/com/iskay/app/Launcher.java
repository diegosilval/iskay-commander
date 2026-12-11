package com.iskay.app;

/**
 * Main class of the executable JAR. It must NOT extend {@code Application}: when the main
 * class does, the Java launcher demands JavaFX on the module path and fails with
 * "JavaFX runtime components are missing".
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        IskayApp.main(args);
    }
}
