package cn.paperfly.workbench;

/** Identifies the shell-only Xiaomi input restriction without guessing when the property is unavailable. */
final class LiveInputCompatibility {
    static final String SECURE_INPUT_PROPERTY="persist.security.adbinput";
    static final String SECURE_INPUT_BLOCKED="secureInputBlocked";

    private LiveInputCompatibility() {}

    static boolean needsSecureInputGuide(String manufacturer,int serviceUid,String property,boolean securityRejected){
        if(!"xiaomi".equalsIgnoreCase(manufacturer)||serviceUid!=2000)return false;
        return securityRejected||"0".equals(property)||"false".equalsIgnoreCase(property);
    }

    static boolean isSecurityRejection(Throwable error){
        while(error!=null){
            if(error instanceof SecurityException)return true;
            error=error.getCause();
        }
        return false;
    }
}
