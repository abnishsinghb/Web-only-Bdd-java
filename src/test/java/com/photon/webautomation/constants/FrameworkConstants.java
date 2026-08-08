package com.photon.webautomation.constants;

/**
 * One place for paths and magic values. If a literal appears in two classes,
 * it belongs here - that is the only rule this class needs.
 */
public final class FrameworkConstants {

    private FrameworkConstants() {
    }

    public static final String TARGET_DIR        = "target";
    public static final String SCREENSHOT_DIR    = TARGET_DIR + "/screenshots";
    public static final String LOG_DIR           = TARGET_DIR + "/logs";
    public static final String CUCUMBER_REPORTS  = TARGET_DIR + "/cucumber-reports";
    public static final String ALLURE_RESULTS    = TARGET_DIR + "/allure-results";
    public static final String RERUN_FILE        = TARGET_DIR + "/rerun.txt";

    public static final String TESTDATA_DIR      = "testdata/";
    public static final String SCHEMA_DIR        = "schemas/";

    public static final String GLUE_PACKAGE      = "com.photon.webautomation";
    public static final String FEATURES_PATH     = "src/test/resources/features";

    public static final int STALE_ELEMENT_RETRIES = 2;
}
