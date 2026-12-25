#!/bin/bash
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
J=$W/tools/jdk25/bin/java
MC=/tmp/gradle-home/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-intermediary/1.21.11-loom.mappings.1_21_11.layered+hash.253056520-v2/minecraft-merged-intermediary-1.21.11-loom.mappings.1_21_11.layered+hash.253056520-v2.jar
CP=$(find $W/tools/gradle-home/caches/modules-2 -name 'asm-9.10.1.jar' -o -name 'asm-tree-9.10.1.jar' -o -name 'gson-2.13.2.jar' | tr '\n' ':')
cd $W/tools/audit && $J -cp "$CP:." MixinAudit $W/hud-1.21.11/build/libs/astral-hud-0.5.0-mc1.21.11.jar $MC 2>&1 | tail -${1:-8}
