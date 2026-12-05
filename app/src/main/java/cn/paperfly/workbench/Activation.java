package cn.paperfly.workbench;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class Activation {
    static final String COMMAND = "adb shell 'APK=$(pm path " + BuildConfig.APPLICATION_ID + " | cut -d: -f2 | head -n 1); "
            + "if [ -n \"$APK\" ] && SCRIPT=$(unzip -p \"$APK\" assets/activate.sh) && [ -n \"$SCRIPT\" ]; "
            + "then printf \"%s\\n\" \"$SCRIPT\" | sh; else exit 1; fi'";
    private Activation() {}

    // Keep the file available to USB launchers shipped before APK assets were supported.
    static void writeScript(Context context) throws IOException {
        File dir = context.getExternalFilesDir(null);
        if (dir == null) throw new IOException("应用文件目录不可用，请解锁设备后重试");
        File temporary = new File(dir, "activate.sh.tmp");
        try (FileOutputStream out = new FileOutputStream(temporary)) {
            out.write(scriptBody(context).getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!temporary.renameTo(new File(dir, "activate.sh"))) throw new IOException("无法生成 USB 激活脚本");
    }

    static String scriptBody(Context context) throws IOException {
        try (InputStream script = context.getAssets().open("activate.sh")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int count; (count = script.read(buffer)) != -1; ) bytes.write(buffer, 0, count);
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static String rootScriptBody(UUID request) {
        // Never execute the USB script or follow files in the shell-owned temporary directory as root.
        return "PATH=/system/bin; export PATH\n"
                + "[ \"$(id -u)\" = 0 ] || exit 41\n"
                + "APK=$(pm path --user 0 " + BuildConfig.APPLICATION_ID + " | sed -n 's/^package://p' | head -n 1)\n"
                + "[ -r \"$APK\" ] && [ -x /system/bin/app_process ] && [ -x /system/bin/nohup ] || exit 42\n"
                + "CLASSPATH=\"$APK\" /system/bin/nohup /system/bin/app_process /system/bin"
                + " cn.paperfly.workbench.StandaloneServer " + request + " >/dev/null 2>&1 </dev/null &\n";
    }
}
