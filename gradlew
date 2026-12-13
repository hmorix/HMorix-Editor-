#!/bin/sh

# Attempt to set APP_HOME
# Resolve links: $0 may be a link
app_path=$0
while [ -h "$app_path" ] ; do
    ls=$(ls -ld "$app_path")
    link=$(expr "$ls" : '.*-> \(.*\)$')
    if expr "$link" : '/.*' > /dev/null; then
        app_path=$link
    else
        app_path=$(dirname "$app_path")"/$link"
    fi
done

APP_HOME=$(cd "$(dirname "$app_path")" && pwd -P) || exit
CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

if [ -n "$JAVA_HOME" ] ; then
    JAVACMD=$JAVA_HOME/bin/java
else
    JAVACMD=java
fi

if [ ! -f "$CLASSPATH" ] ; then
    echo "ERROR: gradle/wrapper/gradle-wrapper.jar not found. Run 'gradle wrapper' or sync in Android Studio." >&2
    exit 1
fi

exec "$JAVACMD" -Xmx64m -Xms64m -Dorg.gradle.appname="gradlew" -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
