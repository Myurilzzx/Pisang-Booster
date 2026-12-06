#!/system/bin/sh
SKIPUNZIP=0

STATE_DIR="/data/adb/banana_booster"
mkdir -p "$STATE_DIR"

if [ ! -f "$STATE_DIR/profiles.conf" ]; then
  cp -f "$MODPATH/config/profiles.conf" "$STATE_DIR/profiles.conf"
  ui_print "- Konfigurasi default disalin ke $STATE_DIR/profiles.conf"
else
  ui_print "- Menggunakan konfigurasi profiles.conf yang sudah ada"
fi

set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/bin/bbctl" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/action.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755

ui_print "- Banana Booster v0.2.0 siap dipakai (universal CPU/GPU sysfs)"
