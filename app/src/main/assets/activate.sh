#!/system/bin/sh
[ "$(id -u)" = 2000 ] || { echo 'Use a standard ADB shell for this activation'; exit 1; }
APK=$(pm path cn.paperfly.workbench.smooth | sed -n 's/^package://p' | head -n 1)
[ -n "$APK" ] || { echo 'OpenWorkbench is not installed'; exit 1; }
PID_FILE=/data/local/tmp/paperfly-smooth-server.pid
if [ -f "$PID_FILE" ]; then
  OLD=$(cat "$PID_FILE")
  case "$OLD" in ''|*[!0-9]*) ;; *)
    NAME=$(tr '\000' ' ' 2>/dev/null < /proc/$OLD/cmdline)
    case "$NAME" in paperfly_smooth_server*) kill "$OLD" 2>/dev/null; sleep 1 ;; esac
  esac
fi
CLASSPATH="$APK" nohup app_process /system/bin cn.paperfly.workbench.StandaloneServer \
  > /data/local/tmp/paperfly-smooth-server.log 2>&1 < /dev/null &
echo $! > "$PID_FILE"
echo 'OpenWorkbench helper started. Open the app to check activation.'
