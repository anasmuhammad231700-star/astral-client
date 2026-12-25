#!/bin/bash
# headless screenshots of the 26.4 home/menu (Xvfb + Mesa llvmpipe). The client prints "ASTRAL-SHOT: <name>"
# (SmokeTest, -Dastral.homeshots264); this script grabs the X display at each marker into shots/v11home/.
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
OUT=$W/shots/v11home
mkdir -p /tmp/ac $OUT
export JAVA_TOOL_OPTIONS="-Dastral.smoke=true -Dastral.homeshots264=true"
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :79 -screen 0 1600x900x24 > /tmp/ac/xvfb264.log 2>&1 &
XP=$!
sleep 2
export DISPLAY=:79
LOG=/tmp/ac/run264.log
: > $LOG
( bash $W/v11menu/g-local.sh hud-26.4 runClient --args="--width 1600 --height 900" >> $LOG 2>&1; echo "exit $?" >> $LOG ) &
seen=""
for i in $(seq 1 600); do
  sleep 0.5
  for n in $(grep -o "ASTRAL-SHOT: [a-z_]*" $LOG | awk '{print $2}'); do
    case " $seen " in *" $n "*) continue;; esac
    seen="$seen $n"
    [ "$n" = done ] && continue
    import -display :79 -window root $OUT/astral264_v11h_$n.png
  done
  grep -q "^exit " $LOG && break
done
kill $XP 2>/dev/null
