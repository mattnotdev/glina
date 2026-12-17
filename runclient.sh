#!/bin/sh

# exec mvn -q compile exec:java -Dexec.mainClass=dev.karny.glina.GlinaClient -Dexec.args="$*"

mvn -q compile || exit 1

if [ ! -f target/cp.txt ] || [ pom.xml -nt target/cp.txt ]; then
  mvn -q dependency:build-classpath -Dmdep.outputFile=target/cp.txt || exit 1
fi

exec java -cp "target/classes:$(cat target/cp.txt)" dev.karny.glina.GlinaClient "$@"