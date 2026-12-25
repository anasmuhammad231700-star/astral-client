#!/bin/bash
export JAVA_TOOL_OPTIONS="-Dastral.homeshots=true"
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :77 -screen 0 1600x900x24 > /tmp/ac/xvfb.log 2>&1 &
XP=$!
sleep 2
export DISPLAY=:77
/tmp/ac/g.sh hud-1.21.11 runClient --args="--width 1600 --height 900" > /tmp/ac/run121.log 2>&1
echo "exit $?" >> /tmp/ac/run121.log
kill $XP
