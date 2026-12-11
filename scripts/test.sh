#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/classes
find src/main/java src/test/java -name '*.java' > build/test-sources.txt
javac --release 17 -encoding UTF-8 -d build/classes @build/test-sources.txt
java -cp build/classes hotelhub.Main --acceptance rooms.txt
java -cp build/classes RequirementsRegressionTest rooms.txt
