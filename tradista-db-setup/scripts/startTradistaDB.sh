#!/usr/bin/env bash

# Check DERBY_HOME
if [ -z "$DERBY_HOME" ]; then
  echo "ERROR: DERBY_HOME is not set."
  exit 1
fi

echo "Starting the database..."
cd "$DERBY_HOME/bin" || exit 1
sh startNetworkServer