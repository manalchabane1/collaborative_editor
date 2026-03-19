package amu.editor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ServerCentralPush {

    // Le document partage
    static List<String> document = Collections.synchronizedList(new ArrayList<>());
    // liste de clients connectés
    private static  List<ClientHandlerPush> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) throws IOException {
       // creation du serveur sur 1234
        try(ServerSocket serverSocket = new ServerSocket(1234)) {
            System.out.println("Serveur démarré sur le port : " + 1234);
            int ClientCount = 1;

            while(true) {
                // accepter un client
                Socket clientSoc = serverSocket.accept();
                System.out.println("Client " + ClientCount + " connecté: " + clientSoc.getInetAddress() + " sur le port " + clientSoc.getPort());

                ClientHandlerPush handler = new ClientHandlerPush(clientSoc);
                clients.add(handler);
                new Thread(handler).start();

                ClientCount++;
            }
        } catch (SocketException e) {
            System.out.println("Client déconnecté brutalement !");
        }
    }

    // Retirer le client de la liste quand il se déconnecte
    public static void removeClient(ClientHandlerPush handler) {
        clients.remove(handler);
    }

    // une notification d'ajout de ligne.
    public static void broadcastAddLine(int index, String text) {
        synchronized (clients) {
            for(ClientHandlerPush client : clients) {
                client.sendMessage("ADDL " + index + " " + text);
            }
        }
    }

    // une notification de suppression de ligne.
    public static void broadcastRemoveLine(int index) {
        synchronized (clients) {
            for (ClientHandlerPush client : clients) {
                client.sendMessage("RMVL " + index);
            }
        }
    }

    // une notification de modification de ligne.
    public static void broadcastModifyLine(int index, String text) {
        synchronized (clients) {
            for (ClientHandlerPush client : clients) {
                client.sendMessage("MDFL " + index + " " + text);
            }
        }
    }

    // envoie le document complet une seule fois au début
    // pour qu'il récupère l'état actuel.
    public static void sendFullDocument(ClientHandlerPush client) {
        synchronized (document) {
            for (int i = 0; i < document.size(); i++) {
                client.sendMessage("LINE " + (i + 1) + " " + document.get(i));
            }
            client.sendMessage("DONE");
        }
    }
}

