#!/usr/bin/env sh
DIR="$( cd "$( dirname "$0" )" && pwd )"
JAVA_EXE=java
"$JAVA_EXE" -Xmx64m -cp "$DIR/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
