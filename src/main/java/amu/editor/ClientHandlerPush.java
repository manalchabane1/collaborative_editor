//Taches précédentes
/*
package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandlerPush implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public ClientHandlerPush(Socket socket) throws IOException {
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run(){
        try{
            //envoi du doc complet quand un client se connecte
            ServerCentralPush.sendFullDocument(this);

            String request;

            while ((request = in.readLine()) != null){
                System.out.println("Requete recue : " + request);

                //on decoupe max 3 parties commende index texte
                String[] parts = request.split(" ", 3);

                switch (parts[0]) {
                    case "GETD":
                        ServerCentralPush.sendFullDocument(this);
                        break;
                    case "ADDL":
                        if (parts.length < 3) {
                            sendMessage("ERRL ADDL usage : ADDL i texte");
                            break;
                        }

                        try {
                            int index = Integer.parseInt(parts[1]);

                            synchronized (ServerCentralPush.document) {
                                if (index < 1 || index > ServerCentralPush.document.size() + 1) {
                                    sendMessage("ERRL index invalide");
                                    break;
                                }

                                ServerCentralPush.document.add(index - 1, parts[2]);
                            }

                            ServerCentralPush.broadcast("ADDL " + index + " " + parts[2], this);

                        } catch (NumberFormatException e) {
                            sendMessage("ERRL index invalide");
                        }
                        break;
                    case "RMVL":
                        if (parts.length < 2) {
                            sendMessage("ERRL RMVL usage : RMVL i");
                            break;
                        }

                        try{
                            int index = Integer.parseInt(parts[1]);

                            synchronized (ServerCentralPush.document){
                                if (index < 1 || index > ServerCentralPush.document.size()){
                                    sendMessage("ERRL index invalide");
                                    break;
                                }

                                ServerCentralPush.document.remove(index - 1);
                            }

                            ServerCentralPush.broadcast("RMVL " + index, this);
                        }catch (NumberFormatException e){
                            sendMessage("ERRL index invalide");
                        }
                        break;
                    case "MDFL":
                        if (parts.length < 3){
                            sendMessage("ERRL MDFL usage : MDFL i texte");
                            break;
                        }

                        try {
                            int index = Integer.parseInt(parts[1]);

                            synchronized (ServerCentralPush.document){
                                if(index < 1 || index > ServerCentralPush.document.size()){
                                    sendMessage("ERRL index invalide");
                                    break;
                                }
                                ServerCentralPush.document.set(index - 1, parts[2]);
                            }

                             ServerCentralPush.broadcast("MDFL " + index + " " + parts[2], this);
                        } catch (NumberFormatException e){
                            sendMessage("ERRL index invalide");
                        }
                        break;

                    case "CONNECT" :
                        ServerCentralPush.removeClient(this);
                        // c'est un serveur
                        ServerCentralPush.addPeer(this);
                        int nextPort = ServerCentralPush.getNextPeerPort();
                        sendMessage("PORT "+ nextPort);
                        System.out.println("Serveur pair connecté");
                        break;

                    case "ERRL" :
                        break;

                    case "DONE" :
                        break;

                    default:
                        sendMessage("ERRL commande inconnue");
                }
            }
        } catch (IOException e){
            System.out.println("Client déconnecté");
        } finally {
            ServerCentralPush.removeClient(this);

            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    public void sendMessage(String msg){
        out.println(msg);
    }

}

 */
package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ClientHandlerPush implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    // Indique si cette connexion est un serveur pair
    private boolean isPeer = false;
    private boolean registered = false;

    // Buffer temporaire pour reconstruire le document reçu depuis le maître
    private List<String> syncBuffer = new ArrayList<>();

    public ClientHandlerPush(Socket socket) throws IOException {
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try {
            String request;

            while ((request = in.readLine()) != null) {
                System.out.println("Requête reçue : " + request);

                // --- Identification d'un serveur pair ---
                if (request.startsWith("PEER")) {
                    isPeer = true;

                    if (!registered) {
                        ServerCentralPush.addPeer(this);
                        registered = true;

                        // CORRECTION #7 : si ce serveur est le maître, on envoie
                        // le document complet au pair qui vient de se connecter
                        if (ServerCentralPush.isMaster) {
                            ServerCentralPush.sendFullDocument(this);
                        }
                    }

                    System.out.println("Serveur pair enregistré");
                    continue;
                }

                // Réception d'une ligne lors de la synchronisation initiale
                if (request.startsWith("LINE ")) {
                    if (isPeer) {
                        // Le pair reconstruit le document ligne par ligne dans le buffer
                        String[] lineParts = request.split(" ", 3);
                        if (lineParts.length >= 3) {
                            syncBuffer.add(lineParts[2]);
                        }
                    }
                    continue;
                }

                // Fin de la synchronisation initiale
                if (request.equals("DONE")) {
                    if (isPeer) {
                        // On remplace le document local par la version reçue du maître
                        synchronized (ServerCentralPush.document) {
                            ServerCentralPush.document.clear();
                            ServerCentralPush.document.addAll(syncBuffer);
                        }
                        syncBuffer.clear();
                        System.out.println("Document synchronisé depuis le maître");
                    }
                    continue;
                }

                // Enregistrement d'un client ordinaire (non-pair)
                if (!isPeer && !registered) {
                    ServerCentralPush.addClient(this);
                    // Envoi du document complet au nouveau client
                    ServerCentralPush.sendFullDocument(this);
                    registered = true;
                }

                // Réception d'une proposition d'un pair non-maître
                if (request.startsWith("PROP ")) {
                    if (ServerCentralPush.isMaster) {
                        // Le maître traite la proposition et la diffuse
                        String operation = request.substring(5);
                        ServerCentralPush.master.processOperation(operation);
                    }
                    continue;
                }

                // Réception d'un commit diffusé par le maître
                if (request.startsWith("COMMIT ")) {
                    String operation = request.substring(7);
                    // On applique l'opération localement sur ce serveur pair
                    ServerCentralPush.applyOperation(operation);
                    // On notifie les clients locaux connectés à ce pair
                    ServerCentralPush.notifyLocalClients(operation);
                    continue;
                }

                // Traitement des commandes standard (depuis un client)
                String[] parts = request.split(" ", 3);

                switch (parts[0]) {

                    case "GETD":
                        // Le client demande le document complet
                        ServerCentralPush.sendFullDocument(this);
                        break;

                    case "ADDL":
                        if (parts.length < 3) {
                            sendMessage("ERRL ADDL usage : ADDL i texte");
                            break;
                        }
                        try {
                            Integer.parseInt(parts[1]);
                            // Si ce serveur est le maître, il traite directement
                            // Sinon, il transfère la proposition au maître
                            if (ServerCentralPush.isMaster) {
                                ServerCentralPush.master.processOperation(request);
                            } else {
                                ServerCentralPush.forwardToMaster(request);
                            }
                        } catch (NumberFormatException e) {
                            sendMessage("ERRL index invalide");
                        }
                        break;

                    case "RMVL":
                        if (parts.length < 2) {
                            sendMessage("ERRL RMVL usage : RMVL i");
                            break;
                        }
                        try {
                            Integer.parseInt(parts[1]);
                            if (ServerCentralPush.isMaster) {
                                ServerCentralPush.master.processOperation(request);
                            } else {
                                ServerCentralPush.forwardToMaster(request);
                            }
                        } catch (NumberFormatException e) {
                            sendMessage("ERRL index invalide");
                        }
                        break;

                    case "MDFL":
                        if (parts.length < 3) {
                            sendMessage("ERRL MDFL usage : MDFL i texte");
                            break;
                        }
                        try {
                            Integer.parseInt(parts[1]);
                            if (ServerCentralPush.isMaster) {
                                ServerCentralPush.master.processOperation(request);
                            } else {
                                ServerCentralPush.forwardToMaster(request);
                            }
                        } catch (NumberFormatException e) {
                            sendMessage("ERRL index invalide");
                        }
                        break;

                    case "ERRL":
                        // Erreur reçue, ignorée côté serveur
                        break;

                    default:
                        sendMessage("ERRL commande inconnue");
                }
            }
        } catch (IOException e) {
            System.out.println("Client déconnecté");
        } finally {
            // Nettoyage : retrait des listes clients et pairs
            ServerCentralPush.removeClient(this);
            ServerCentralPush.removePeer(this);

            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public void sendMessage(String msg) {
        out.println(msg);
        out.flush();
    }

    /**
     * Marque ce handler comme pair (appelé depuis connectToMaster
     * avant le démarrage du thread).
     */
    public void setPeer(boolean peer) {
        this.isPeer = peer;
        this.registered = peer;
    }
}