#!/bin/bash
# headless screenshots of the 1.21.11 home/menu (Xvfb + Mesa llvmpipe); shots land in hud-1.21.11/run/screenshots/astral_v11h_*.png
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
mkdir -p /tmp/ac
export JAVA_TOOL_OPTIONS="-Dastral.homeshots=true"
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :77 -screen 0 1600x900x24 > /tmp/ac/xvfb.log 2>&1 &
XP=$!
sleep 2
export DISPLAY=:77
bash $W/v11menu/g-local.sh hud-1.21.11 runClient --args="--width 1600 --height 900" > /tmp/ac/run121.log 2>&1
echo "exit $?" >> /tmp/ac/run121.log
kill $XP
