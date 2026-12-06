#!/system/bin/sh
MODDIR="${0%/*}"
STATE_DIR="/data/adb/banana_booster"
mkdir -p "$STATE_DIR"

# Tunggu boot selesai supaya sysfs & service Android siap
while [ "$(getprop sys.boot_completed)" != "1" ]; do
  sleep 2
done
sleep 3

if [ ! -f "$STATE_DIR/profiles.conf" ] && [ -f "$MODDIR/config/profiles.conf" ]; then
  cp -f "$MODDIR/config/profiles.conf" "$STATE_DIR/profiles.conf"
fi

# Pastikan pendinginan & override gestur/DND tidak nyangkut dari sesi sebelumnya
echo "0" > "$STATE_DIR/cooling" 2>/dev/null
if [ -f "$STATE_DIR/saved_back_left" ] || [ -f "$STATE_DIR/saved_back_right" ] || [ -f "$STATE_DIR/saved_policy_control" ]; then
  "$MODDIR/bin/bbctl" set gesture 0 >/dev/null 2>&1
fi
if [ -f "$STATE_DIR/saved_zen_mode" ] || [ -f "$STATE_DIR/saved_heads_up" ]; then
  "$MODDIR/bin/bbctl" set dnd 0 >/dev/null 2>&1
fi

# Terapkan mode default dari konfigurasi
MODE_FILE="$STATE_DIR/mode"
if [ -f "$MODE_FILE" ]; then
  INIT_MODE="$(cat "$MODE_FILE" 2>/dev/null)"
else
  INIT_MODE="seimbang"
fi

"$MODDIR/bin/bbctl" profile "${INIT_MODE:-seimbang}" >/dev/null 2>&1

# Pastikan APK pendamping & izinnya terpasang (fallback bila flash lewat recovery)
(
  i=0
  while [ "$i" -lt 15 ]; do
    /system/bin/pm path android >/dev/null 2>&1 && break
    sleep 2
    i=$((i + 1))
  done
  BB_TARGET_DIR="$MODDIR"
  BB_PRINT_MODE="quiet"
  . "$MODDIR/bin/install_apk.sh"
) >/dev/null 2>&1 &
