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

# Pastikan pendinginan tidak nyangkut dari sesi sebelumnya
echo "0" > "$STATE_DIR/cooling" 2>/dev/null

# Terapkan mode default dari konfigurasi
MODE_FILE="$STATE_DIR/mode"
if [ -f "$MODE_FILE" ]; then
  INIT_MODE="$(cat "$MODE_FILE" 2>/dev/null)"
else
  INIT_MODE="seimbang"
fi

"$MODDIR/bin/bbctl" profile "${INIT_MODE:-seimbang}" >/dev/null 2>&1
