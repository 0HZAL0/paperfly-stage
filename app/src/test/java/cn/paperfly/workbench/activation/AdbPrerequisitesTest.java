package cn.paperfly.workbench.activation;

import org.junit.Test;
import static org.junit.Assert.*;

public final class AdbPrerequisitesTest {
    @Test public void honorDisabledAdbNeedsChargingSettingGuidance(){
        assertTrue(AdbPrerequisites.connectionHint("HONOR",0,1,-1).contains("仅充电"));
        assertTrue(AdbPrerequisites.connectionHint("HONOR",1,1,0).contains("仅充电"));
    }
    @Test public void missingVendorKeyDoesNotClaimItIsDisabled(){
        assertFalse(AdbPrerequisites.connectionHint("HONOR",1,1,-1).contains("仅充电"));
    }
    @Test public void otherDevicesDoNotRequireUsbDebuggingForWirelessConnection(){
        assertFalse(AdbPrerequisites.connectionHint("Google",0,1,0).contains("仅充电"));
        assertFalse(AdbPrerequisites.needsChargingGuide("vivo"));
    }
    @Test public void wirelessOffIsReportedBeforeDiscoveryFailure(){
        assertTrue(AdbPrerequisites.connectionHint("HONOR",1,0,1).contains("无线调试已关闭"));
    }
    @Test public void xiaomiNeedsSecuritySettingsGuidance(){
        assertTrue(AdbPrerequisites.needsXiaomiSecurityGuide("Xiaomi"));
        assertTrue(AdbPrerequisites.needsXiaomiSecurityGuide("Redmi"));
        assertTrue(AdbPrerequisites.needsXiaomiSecurityGuide("POCO"));
        assertFalse(AdbPrerequisites.needsXiaomiSecurityGuide("HONOR"));
        assertFalse(AdbPrerequisites.needsXiaomiSecurityGuide("samsung"));
        assertTrue(AdbPrerequisites.connectionHint("Xiaomi",1,1,-1).contains("USB 调试（安全设置）"));
    }
    @Test public void xiaomiUsersSeeSecureInputGuidanceBeforeActivation(){
        assertTrue(AdbPrerequisites.needsSecureInputGuide("Xiaomi"));
        assertTrue(AdbPrerequisites.needsSecureInputGuide("xiaomi"));
        assertTrue(AdbPrerequisites.needsSecureInputGuide("Redmi"));
        assertFalse(AdbPrerequisites.needsSecureInputGuide("HONOR"));
        assertFalse(AdbPrerequisites.needsSecureInputGuide("Google"));
    }
}
