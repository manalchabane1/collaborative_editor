## Collaborative editor

Projet applications réseaux L3 Informatique(AMU).

Ce projet implémente un éditeur de texte collaboratif basé sur une architecture client/serveur avec un serveur maître.

## Membres de l'équipe :
- Binôme 1: *CHABANE* *Manal* 
- Binôme 2: *BENZAID* *Macilia* 

## Compilation : 
Depuis le dossier du projet :  
`./gradlew clean build `   
`./gradlew classes `

## Exécution :  
1. Lancer le dispatch :  
`java -cp build/classes/java/main:build/resources/main amu.editor.ServerDispatch 9000`  


2. Lancer le serveur maître :  
`java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1234`    


3. Lancer les serveurs secondaires :   
`java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1235`  
`java -cp build/classes/java/main:build/resources/main amu.editor.ServerCentralPush 127.0.0.1 1236`    


4. Lancer les clients :   
Client connecté au serveur sur le port 1235 :   
`java -Dport=1235 --module-path $(find ~/.gradle -name "javafx-*.jar" | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient`  

   Client connecté au serveur sur le port 1236 :   
`java -Dport=1236 --module-path $(find ~/.gradle -name "javafx-*.jar" | grep linux | tr '\n' ':') --add-modules javafx.controls,javafx.fxml -cp build/classes/java/main:build/resources/main amu.editor.GUIClient`  

## Lancement de premier script "Scenario_1.sh" : 
* Donner les permessions :` chmod +x Scenario_1.sh `
* Lancement de l'éxécution : `./Scenario_1.sh`   

## Lancement de deuxieme script "Scenario_1.sh" :
* Donner les permessions :` chmod +x Scenario_2.sh `
* Lancement de l'éxécution : `./Scenario_2.sh` 

## Lancement de troisieme script "Scenario_3.sh" :
* Donner les permessions :` chmod +x Scenario_3.sh `
* Lancement de l'éxécution : `./Scenario_3.sh`   

## Lancement de quatrieme script "Scenario_4.sh" :
* Donner les permessions :` chmod +x Scenario_4.sh `
* Lancement de l'éxécution : `./Scenario_4.sh` 

## Lancement de sinqieme script "Scenario_5.sh" :
* Donner les permessions :` chmod +x Scenario_5.sh `
* Lancement de l'éxécution : `./Scenario_5.sh`   

## Lancement de sixieme script "Scenario_6.sh" :
* Donner les permessions :` chmod +x Scenario_6.sh `
* Lancement de l'éxécution : `./Scenario_6.sh` 
