#!/bin/bash
JAVAFX=$(find ~/.gradle -name "javafx-*.jar" | grep linux | tr '\n' ':')

case $1 in
    server)
        # shellcheck disable=SC2068
        java -cp build/classes/java/main amu.editor.ServerCentralPush ${@:2}
        ;;
    peer)
        java -cp build/classes/java/main amu.editor.ServerCentralPush localhost 1234
        ;;
    client)
        java -Dport=${2:-1234} --module-path $JAVAFX --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient
        ;;
esac