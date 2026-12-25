#!/bin/bash
export JAVA_HOME=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/jdk25
export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_USER_HOME=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/gradle-home
exec /workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/tools/gradle-9.9.4/bin/gradle --console=plain "$@"
