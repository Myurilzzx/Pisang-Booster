#!/system/bin/sh
MODDIR="${0%/*}"
STATE_DIR="/data/adb/banana_booster"
CUR_MODE="$(cat "$STATE_DIR/mode" 2>/dev/null)"

case "$CUR_MODE" in
  hemat)    NEXT="seimbang" ;;
  seimbang) NEXT="turbo" ;;
  *)        NEXT="hemat" ;;
esac

echo "- Mengganti mode Banana Booster: ${CUR_MODE:-seimbang} -> $NEXT"
"$MODDIR/bin/bbctl" profile "$NEXT"
