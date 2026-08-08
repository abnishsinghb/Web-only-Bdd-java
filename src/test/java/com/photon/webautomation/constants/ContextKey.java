package com.photon.webautomation.constants;

/**
 * Keys for the per-scenario data store.
 *
 * WHY AN ENUM AND NOT STRINGS: ctx.get("logedInUser") compiles and returns null;
 * ctx.get(ContextKey.LOGED_IN_USER) does not compile. A typo becomes a build
 * failure instead of a NullPointerException 30 minutes into a regression run.
 */
public enum ContextKey {

    LOGGED_IN_USER,
    CART_ITEM_COUNT,
    LAST_PRODUCT_NAME,
    ORDER_TOTAL,
    LAST_ERROR_MESSAGE,
    CORRELATION_ID
}
