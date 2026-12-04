#!/usr/bin/env bash

# Resolve script directory
SCRIPT_HOME=$(dirname "$(readlink -f "${BASH_SOURCE[0]}")")

export TRADISTA_VERSION="$(cat "$SCRIPT_HOME/tradista-version.txt")"

# Optionally set the Java home
#export JAVA_HOME="path of your Java home"

if [[ -z "$TRADISTA_VERSION" ]]; then
  echo "ERROR: TRADISTA_VERSION is not defined"
  exit 1
fi
