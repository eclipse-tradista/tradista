#!/usr/bin/env bash

# Resolve script directory
SCRIPT_HOME=$(dirname "$(readlink -f "$0")")

# Get the Tradista version
source "$SCRIPT_HOME/../../../../../tradista-scripts-common/env/tradista-env.sh"

# client lib directory
CLIENTLIBS_DIR="$SCRIPT_HOME/../../../../target/app-client-$TRADISTA_VERSION-bin/app-client-$TRADISTA_VERSION/lib"

# Detect OS and CPU architecture for JavaFX native libraries
OS_NAME=$(uname -s)
ARCH_NAME=$(uname -m)

case "$OS_NAME" in
  Linux)
    JAVAFX_PLATFORM="linux"
    ;;
  Darwin)
    case "$ARCH_NAME" in
      arm64|aarch64)
        JAVAFX_PLATFORM="mac-aarch64"
        ;;
      x86_64)
        JAVAFX_PLATFORM="mac"
        ;;
      *)
        echo "ERROR: Unsupported macOS architecture: $ARCH_NAME" >&2
        exit 1
        ;;
    esac
    ;;
  *)
    echo "ERROR: Unsupported operating system: $OS_NAME" >&2
    exit 1
    ;;
esac

# determine java command
if [ -n "$JAVA_HOME" ]; then
  JAVA_CMD="$JAVA_HOME/bin/java"
else
  JAVA_CMD="java"
fi

"$JAVA_CMD" -Djava.naming.factory.initial=org.wildfly.naming.client.WildFlyInitialContextFactory -Djava.naming.provider.url=remote+http://localhost:8080 -Dprism.allowhidpi=false --add-modules=javafx.controls,javafx.media,javafx.fxml --module-path "$CLIENTLIBS_DIR/javafx:$CLIENTLIBS_DIR/javafx/$JAVAFX_PLATFORM" -cp "$CLIENTLIBS_DIR/*" org.eclipse.tradista.core.common.ui.view.MainEntry

echo "Tradista Client started."