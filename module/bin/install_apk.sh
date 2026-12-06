#!/system/bin/sh
# Helper all-in-one: pasang BananaBooster.apk dan beri izin otomatis saat flash/boot.

bb_install_run() {
  MODDIR="${BB_TARGET_DIR:-${0%/*}/..}"
  PRINT_MODE="${BB_PRINT_MODE:-stdout}"
  STATE_DIR="/data/adb/banana_booster"
  PKG="com.banana.booster"
  APK="$MODDIR/app/BananaBooster.apk"

  bb_log() {
    case "$PRINT_MODE" in
      ui)
        if command -v ui_print >/dev/null 2>&1; then
          ui_print "$1"
        else
          echo "$1"
        fi
        ;;
      quiet) ;;
      *) echo "$1" ;;
    esac
  }

  [ -f "$APK" ] || return 0
  mkdir -p "$STATE_DIR"

  PM="/system/bin/pm"
  [ -x "$PM" ] || PM="$(command -v pm 2>/dev/null)"
  CMD="/system/bin/cmd"
  [ -x "$CMD" ] || CMD="$(command -v cmd 2>/dev/null)"
  APPOPS="/system/bin/appops"
  [ -x "$APPOPS" ] || APPOPS="$(command -v appops 2>/dev/null)"
  DUMPSYS="/system/bin/dumpsys"
  [ -x "$DUMPSYS" ] || DUMPSYS="$(command -v dumpsys 2>/dev/null)"
  SETTINGS="/system/bin/settings"
  [ -x "$SETTINGS" ] || SETTINGS="$(command -v settings 2>/dev/null)"

  if [ -z "$PM" ] || ! "$PM" path android >/dev/null 2>&1; then
    bb_log "- PackageManager belum aktif, APK & izin akan dipasang otomatis saat boot"
    return 0
  fi

  if command -v sha256sum >/dev/null 2>&1; then
    NEW_SIG="$(sha256sum "$APK" 2>/dev/null | cut -d' ' -f1)"
  else
    NEW_SIG="$(wc -c < "$APK" 2>/dev/null | tr -d ' ')"
  fi

  PKG_OK=0
  "$PM" path "$PKG" >/dev/null 2>&1 && PKG_OK=1
  OLD_SIG="$(cat "$STATE_DIR/apk.sig" 2>/dev/null)"

  if [ "$PKG_OK" -eq 0 ] || [ "$NEW_SIG" != "$OLD_SIG" ]; then
    bb_log "- Memasang aplikasi pendamping Banana Booster..."
    APK_SIZE="$(wc -c < "$APK" 2>/dev/null | tr -d ' ')"
    INSTALL_OK=0

    if [ -n "$APK_SIZE" ] && [ "$APK_SIZE" -gt 0 ] 2>/dev/null; then
      if "$PM" install -r -d -g -S "$APK_SIZE" < "$APK" >/dev/null 2>&1; then
        INSTALL_OK=1
      fi
    fi

    if [ "$INSTALL_OK" -eq 0 ]; then
      TMP_APK="/data/local/tmp/.banana_booster_install.apk"
      cp -f "$APK" "$TMP_APK" 2>/dev/null
      chmod 0644 "$TMP_APK" 2>/dev/null
      if "$PM" install -r -d -g "$TMP_APK" >/dev/null 2>&1; then
        INSTALL_OK=1
      elif "$PM" install -r "$TMP_APK" >/dev/null 2>&1; then
        INSTALL_OK=1
      fi
      rm -f "$TMP_APK"
    fi

    if "$PM" path "$PKG" >/dev/null 2>&1; then
      echo "$NEW_SIG" > "$STATE_DIR/apk.sig"
      rm -f "$STATE_DIR/perms.sig"
      bb_log "- Aplikasi Banana Booster berhasil dipasang"
    else
      bb_log "! Pemasangan APK tertunda, akan dicoba ulang saat boot"
      return 0
    fi
  fi

  if "$PM" path "$PKG" >/dev/null 2>&1 && [ "$(cat "$STATE_DIR/perms.sig" 2>/dev/null)" != "$NEW_SIG" ]; then
    bb_log "- Memberikan izin otomatis (Overlay, Notifikasi, Media, Baterai)..."

    "$PM" grant "$PKG" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1

    if [ -n "$APPOPS" ]; then
      "$APPOPS" set "$PKG" SYSTEM_ALERT_WINDOW allow >/dev/null 2>&1
      "$APPOPS" set --uid "$PKG" SYSTEM_ALERT_WINDOW allow >/dev/null 2>&1
      "$APPOPS" set "$PKG" RUN_IN_BACKGROUND allow >/dev/null 2>&1
      "$APPOPS" set "$PKG" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
      "$APPOPS" set "$PKG" AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore >/dev/null 2>&1
    fi

    if [ -n "$DUMPSYS" ]; then
      "$DUMPSYS" deviceidle whitelist +"$PKG" >/dev/null 2>&1
    fi

    LISTENER="$PKG/$PKG.MediaListenerService"
    LISTENER_OK=0
    if [ -n "$CMD" ]; then
      "$CMD" notification allow_listener "$LISTENER" >/dev/null 2>&1 && LISTENER_OK=1
    fi
    if [ "$LISTENER_OK" -eq 0 ] && [ -n "$SETTINGS" ]; then
      CUR_LISTENERS="$("$SETTINGS" get secure enabled_notification_listeners 2>/dev/null)"
      case ":$CUR_LISTENERS:" in
        *":$LISTENER:"*) ;;
        *)
          if [ -z "$CUR_LISTENERS" ] || [ "$CUR_LISTENERS" = "null" ]; then
            "$SETTINGS" put secure enabled_notification_listeners "$LISTENER" >/dev/null 2>&1
          else
            "$SETTINGS" put secure enabled_notification_listeners "$CUR_LISTENERS:$LISTENER" >/dev/null 2>&1
          fi
          ;;
      esac
    fi

    echo "$NEW_SIG" > "$STATE_DIR/perms.sig"
    bb_log "- Izin aplikasi Banana Booster aktif"
  fi
}

bb_install_run
