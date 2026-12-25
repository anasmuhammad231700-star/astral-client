#!/bin/bash
# local Gradle wrapper: own Gradle 9.4.0 + own GRADLE_USER_HOME; reuses the shared JDK 21 read-only
D=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/hud-1.8.9
export JAVA_HOME=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/jdk21
export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_USER_HOME=/tmp/gh189
cd $D && exec $D/tools/gradle-9.4.0/bin/gradle --console=plain --project-cache-dir /tmp/pc189 "$@"
