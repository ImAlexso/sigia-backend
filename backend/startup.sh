#!/bin/sh
set -e

/usr/sbin/sshd

exec sh -c "java $JAVA_OPTS -jar /app/app.jar"