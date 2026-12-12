#!/system/bin/sh
MODDIR="${0%/*}"

# Kembalikan thermal, wifi, gestur, & DND ke kondisi normal sebelum modul dihapus
"$MODDIR/bin/bbctl" restore >/dev/null 2>&1
cmd thermalservice reset >/dev/null 2>&1
cmd wifi force-low-latency-mode disabled >/dev/null 2>&1
cmd wifi force-hi-perf-mode disabled >/dev/null 2>&1

# Kembalikan batas max CPU/GPU ke maksimum hardware masing-masing
if [ -w /proc/ppm/policy/hard_userlimit_min_cpu_freq ] && [ -w /proc/ppm/policy/hard_userlimit_max_cpu_freq ]; then
  idx=0
  for p in /sys/devices/system/cpu/cpufreq/policy*; do
    [ -d "$p" ] || continue
    printf '%s -1\n' "$idx" > /proc/ppm/policy/hard_userlimit_min_cpu_freq 2>/dev/null
    printf '%s -1\n' "$idx" > /proc/ppm/policy/hard_userlimit_max_cpu_freq 2>/dev/null
    idx=$((idx + 1))
  done
fi

for p in /sys/devices/system/cpu/cpufreq/policy*; do
  [ -d "$p" ] || continue
  MAXF="$(cat "$p/cpuinfo_max_freq" 2>/dev/null)"
  [ -n "$MAXF" ] && echo "$MAXF" > "$p/scaling_max_freq" 2>/dev/null
done

for g in /sys/class/devfreq/*mali* /sys/class/devfreq/*gpu* /sys/class/misc/mali0/device/devfreq/* /sys/class/kgsl/kgsl-3d0/devfreq; do
  [ -d "$g" ] || continue
  AVAIL="$(cat "$g/available_frequencies" 2>/dev/null)"
  if [ -n "$AVAIL" ]; then
    BEST_MAX=0
    for f in $AVAIL; do
      [ "$f" -gt "$BEST_MAX" ] 2>/dev/null && BEST_MAX="$f"
    done
    [ "$BEST_MAX" -gt 0 ] && echo "$BEST_MAX" > "$g/max_freq" 2>/dev/null
  fi
done

# Hapus aplikasi pendamping & data state modul
/system/bin/pm uninstall com.banana.booster >/dev/null 2>&1
rm -rf /data/adb/banana_booster
