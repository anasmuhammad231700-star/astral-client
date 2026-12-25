#!/bin/bash
# headless screenshots of the 1.8.9 home/menu (Xvfb + Mesa llvmpipe). The client prints "ASTRAL-SHOT: <name>"
# (DevSmokeTest, -Dastral.homeshots189); this script grabs the X display at each marker into shots/v11home/.
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
OUT=$W/shots/v11home
mkdir -p /tmp/ac $OUT
export JAVA_TOOL_OPTIONS="-Dastral.smoketest189=true -Dastral.homeshots189=true"
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :78 -screen 0 1600x900x24 > /tmp/ac/xvfb189.log 2>&1 &
XP=$!
sleep 2
export DISPLAY=:78
LOG=/tmp/ac/run189.log
: > $LOG
( bash $W/hud-1.8.9/g.sh runClient --args="--width 1600 --height 900" >> $LOG 2>&1; echo "exit $?" >> $LOG ) &
seen=""
for i in $(seq 1 600); do
  sleep 0.5
  for n in $(grep -o "ASTRAL-SHOT: [a-z_]*" $LOG | awk '{print $2}'); do
    case " $seen " in *" $n "*) continue;; esac
    seen="$seen $n"
    [ "$n" = done ] && continue
    import -display :78 -window root $OUT/astral189_v11h_$n.png
  done
  grep -q "^exit " $LOG && break
done
kill $XP 2>/dev/null
