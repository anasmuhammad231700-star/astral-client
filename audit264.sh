#!/bin/bash
# Mixin audit for the 26.4 HUD jar (unobfuscated: no mapping step)
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
J=$W/tools/jdk25/bin/java
MC=$(find /tmp/gradle-home/caches/fabric-loom/minecraftMaven -name 'minecraft-merged-deobf-26.4.jar' | head -1)
CP=$(find /tmp/gradle-home/caches/modules-2 -name 'asm-9.10.1.jar' -o -name 'asm-tree-9.10.1.jar' -o -name 'gson-2.15.0.jar' | tr '\n' ':')
cd $W/tools/audit && $J -cp "$CP:." MixinAudit $W/hud-26.4/build/libs/astral-hud-0.5.0-mc26.4.jar $MC 2>&1 | tail -${1:-8}
