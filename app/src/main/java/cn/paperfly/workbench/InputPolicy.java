package cn.paperfly.workbench;

/** Only text/navigation/modifier/stylus keys and allowed pointer sources may cross to an owned app. */
final class InputPolicy {
    static final int SOURCE_CLASS_POINTER = 0x00000002;
    static final int SOURCE_TOUCHSCREEN = 0x00001002;
    static final int SOURCE_MOUSE = 0x00002002;
    static final int SOURCE_STYLUS = 0x00004002;
    static final int SOURCE_BLUETOOTH_STYLUS = 0x0000c002;
    static final int SOURCE_TOUCHPAD = 0x00100002;
    private static final int ALLOWED_POINTER_SOURCES =
            SOURCE_TOUCHSCREEN | SOURCE_MOUSE | SOURCE_STYLUS | SOURCE_BLUETOOTH_STYLUS | SOURCE_TOUCHPAD;

    private InputPolicy(){}

    static boolean allowedKey(int code){
        return code>=7&&code<=23||code>=29&&code<=77||code==92||code==93
                ||code>=111&&code<=124||code>=131&&code<=163||code==204
                ||code>=211&&code<=218||code>=308&&code<=311;
    }

    /**
     * Real tablet digitizers commonly combine pointer source bits (e.g. touchscreen + stylus or
     * Bluetooth stylus). Require the pointer class, at least one allowed pointer device bit, and
     * no disallowed source bits.
     */
    static boolean allowedPointerSource(int source){
        return (source & SOURCE_CLASS_POINTER) != 0
                && (source & ~ALLOWED_POINTER_SOURCES) == 0
                && (source & ~SOURCE_CLASS_POINTER) != 0;
    }
}
