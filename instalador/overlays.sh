#!/system/bin/sh
# Executado via ADB apenas em AC1041-X7 com o firmware conferido.
set -eu
cd "$(dirname "$0")"
base=/vendor/overlay
action=$1
shift
test "$action" = instalar || test "$action" = restaurar || exit 2
test "$#" -gt 0 || exit 2
test "$(id -u)" = 0
test "$(getprop ro.product.model)" = AC1041-X7
test "$(getprop ro.build.display.id)" = KSD.FJ350.ZX.PT.240509
test -d "$base" && test ! -L "$base" || exit 3
grep -q ' /vendor ext4 ro,' /proc/mounts
check() {
  case "$1" in
    KsdSettingsPtBR) file=KsdSettingsPtBROverlay.apk ;;
    PowerPtBR|FactoryPtBR|BluetoothPtBR|DevPtBR) file=$1.apk ;;
    *) exit 4 ;;
  esac
  dir=$base/$1
  path=$dir/$file
  test ! -L "$dir"
  test ! -L "$path"
  test -f "$file"
  if test "$action" = instalar; then
    test ! -e "$dir"
  else
    cmp -s "$file" "$path"
  fi
}
for name in "$@"; do check "$name"; done
made=''
cleanup() {
  rc=$?
  trap - EXIT HUP INT TERM
  set +e
  if test "$rc" != 0 && test "$action" = instalar; then
    for name in $made; do
      case "$name" in
        KsdSettingsPtBR) file=KsdSettingsPtBROverlay.apk ;;
        *) file=$name.apk ;;
      esac
      rm -f "$base/$name/$file" "$base/$name/.part"
      rmdir "$base/$name"
    done
  fi
  sync
  mount -o remount,ro /vendor || exit 8
  grep -q ' /vendor ext4 ro,' /proc/mounts || exit 9
  exit "$rc"
}
mount -o remount,rw /vendor
trap cleanup EXIT
trap 'exit 10' HUP INT TERM
for name in "$@"; do
  check "$name"
  if test "$action" = instalar; then
    mkdir -m 755 "$dir"
    made="$made $name"
    cp "$file" "$dir/.part"
    chmod 644 "$dir/.part"
    cmp -s "$file" "$dir/.part"
    mv "$dir/.part" "$path"
    restorecon -RF "$dir"
  else
    rm "$path"
    rmdir "$dir" || echo "Diretorio preservado: $dir"
  fi
done
