#!/bin/sh

mvn -q compile || exit 1
exec java -cp target/classes dev.karny.glina.GlinaClient "$@"