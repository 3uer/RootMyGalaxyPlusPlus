#!/system/bin/sh
#
# Marks image partitions read-only for the lifetime of this boot.
# Samsung devices do not all expose by-name links at /dev/block/by-name:
# many place them under /dev/block/platform/*/by-name.
#
# Keep diagnostics on stdout because the helper captures a single merged stream.
# The final line remains the numeric count consumed by PartitionReadOnly.countFrom.

count=0
found=0
failed=0

if ! command -v blockdev >/dev/null 2>&1; then
  echo "ERROR: blockdev command is unavailable"
  echo 0
  exit 0
fi

set_partition() {
  name="$1"
  for dir in /dev/block/by-name /dev/block/platform/*/by-name /dev/block/platform/*/*/by-name; do
    [ -d "$dir" ] || continue
    path="$dir/$name"
    [ -e "$path" ] || continue
    found=$((found + 1))
    if output=$(blockdev --setro "$path" 2>&1); then
      # A successful exit is not enough: verify the kernel reports the device as read-only.
      readback=$(blockdev --getro "$path" 2>&1) || readback=""
      if [ "$readback" = "1" ]; then
        count=$((count + 1))
        echo "SET: $path (verified read-only)"
        return 0
      fi
      failed=$((failed + 1))
      echo "VERIFY FAIL: $path: blockdev --getro returned ${readback:-no result}, expected 1"
    else
      failed=$((failed + 1))
      if [ -n "$output" ]; then
        echo "FAIL: $path: $output"
      else
        echo "FAIL: $path: blockdev --setro returned non-zero"
      fi
    fi
  done
  return 0
}

partitions="boot dtbo init_boot vendor_boot super optics prism vbmeta"
for p in $partitions; do
  set_partition "$p"
  set_partition "${p}_a"
  set_partition "${p}_b"
done

if [ "$found" -eq 0 ]; then
  echo "ERROR: no matching by-name block devices found in supported locations"
elif [ "$count" -eq 0 ]; then
  echo "ERROR: found $found candidate(s), but none could be marked read-only"
else
  echo "SUMMARY: protected $count device(s); found $found candidate(s); failed $failed"
fi

# Keep this as the last numeric-only line: the app parses it as the protected count.
echo "$count"
