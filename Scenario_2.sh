#!/bin/bash
cd ~/L3/S6/Réseau/collaborative-editor-manal-chabane-macilia-benzaid/ || exit

echo "=== Compilation ==="
./gradlew clean build
./gradlew classes

echo "=== Lancement dispatch ==="
gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerDispatch 9000; exec bash"
sleep 2

echo "=== Lancement serveur maître ==="
gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1234; exec bash"
sleep 2

echo "=== Lancement serveurs secondaires ==="
gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1235; exec bash"
sleep 2

gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1236; exec bash"
sleep 2

gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1237; exec bash"
sleep 2

gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1238; exec bash"
sleep 2

gnome-terminal -- bash -c "java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1239; exec bash"
sleep 2

echo "=== Lancement clients ==="
gnome-terminal -- bash -c "java -Dport=1235 --module-path \$(find ~/.gradle -name 'javafx-*.jar' | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient; exec bash"

gnome-terminal -- bash -c "java -Dport=1236 --module-path \$(find ~/.gradle -name 'javafx-*.jar' | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient; exec bash"

gnome-terminal -- bash -c "java -Dport=1237 --module-path \$(find ~/.gradle -name 'javafx-*.jar' | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient; exec bash"

gnome-terminal -- bash -c "java -Dport=1238 --module-path \$(find ~/.gradle -name 'javafx-*.jar' | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient; exec bash"

gnome-terminal -- bash -c "java -Dport=1239 --module-path \$(find ~/.gradle -name 'javafx-*.jar' | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient; exec bash"


echo "=== Système prêt ==="