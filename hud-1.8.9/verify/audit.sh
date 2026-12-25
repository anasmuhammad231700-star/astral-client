#!/bin/bash
# usage: verify/audit.sh <mod.jar>   -> mixin target audit against the 1.8.9 intermediary game jar
D=$(cd "$(dirname "$0")" && pwd); J=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/jdk21/bin
L=$D/../tools/gradle-9.4.0/lib; CP=$L/asm-9.9.jar:$L/asm-tree-9.9.jar
mkdir -p /tmp/audit189; $J/javac -nowarn -d /tmp/audit189 -cp $CP $D/MixinAudit.java || exit 2
IM=$(find /tmp/gh189/caches/fabric-loom/minecraftMaven -name '*-intermediary-1.8.9*.jar' | head -1)
[ -z "$IM" ] && { echo "run ./g.sh build first (needs loom cache)"; exit 2; }
$J/java -cp $CP:/tmp/audit189 MixinAudit "$1" "$IM"
