package com.iskay.app;

/** Application-wide constants. */
public final class AppConfig {

    /** "Iskay" means "two" in Quechua: the two panels. */
    public static final String APP_NAME = "Iskay Commander";

    /** Program used by F4. Can be overridden with the "editor" key in the settings file. */
    public static final String DEFAULT_EDITOR = "notepad.exe";

    /** Program used by F3. Can be overridden with the "viewer" key in the settings file. */
    public static final String DEFAULT_VIEWER = "notepad.exe";

    /** Settings file, stored in the user's home directory. */
    public static final String SETTINGS_FILE = ".iskay.properties";

    /**
     * Settings file of the previous name of the app (see ADR-0004). Copied to {@link #SETTINGS_FILE}
     * the first time if the new file does not exist yet. The only place the old name may appear in code.
     */
    public static final String LEGACY_SETTINGS_FILE = ".jcommander.properties";

    private AppConfig() {
    }
}
