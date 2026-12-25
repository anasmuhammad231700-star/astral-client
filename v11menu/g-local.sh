#!/bin/bash
# local build wrapper: GRADLE_USER_HOME on local disk (fuse workspace cannot load gradle native libs)
W=/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work
export JAVA_HOME=$W/tools/jdk25
export PATH=$JAVA_HOME/bin:$PATH
export GRADLE_USER_HOME=/tmp/gh
P=$1; shift
cd $W/$P && exec $W/tools/gradle-9.9.4/bin/gradle --console=plain --project-cache-dir /tmp/pc-$P "$@"
