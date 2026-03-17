package amu.editor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class ServerCentral {

    // liste de lignes
    // synchronisé pour l'accés concurrent
    static List<String> document = Collections.synchronizedList(new ArrayList<>());
    // liste de clients connectés
    private static  List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) throws IOException {
       /* if(args.length != 1) {
            System.out.println("ERROR : Vous avez oublier le <Port>");
            return;
        } */
        // le port
        //int Port = Integer.parseInt(args[0]);
        try(ServerSocket serverSocket = new ServerSocket(1234)) {
            System.out.println("Serveur démarré sur le port : " + 1234);
            int ClientCount = 1;

            while(true) {
                // accepter la connexion avec le client
                Socket client = serverSocket.accept();
                // Socket client = socket.accept();
                System.out.println("Client " + ClientCount + " connecté: " + client.getInetAddress() + " sur le port " + client.getPort());

                ClientHandler handler = new ClientHandler(client);
                clients.add(handler);
                new Thread(handler).start();

                ClientCount++;
            }
        } catch (SocketException e) {
            System.out.println("Client déconnecté brutalement !");
        }
    }

    // Retirer le client lorsque il est déconneté
    public static void removeClient(ClientHandler handler) {
        clients.remove(handler);
    }

    // notifier tous les clients
    // diffuser le documents eniter à tous les clients connectés.
    public static void broadcastDocument() {
        synchronized (document) {
            for(ClientHandler c : clients) {
                c.sendDocument(document);
            }
        }
    }
}
