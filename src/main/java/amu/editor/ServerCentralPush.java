package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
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
    // liste des serveurs connectés
    private static List<ClientHandlerPush> peers = Collections.synchronizedList(new ArrayList<>());
    // le port du départ
    public static int lastPeerPort = 1234;

    public static void main(String[] args) throws IOException {
       // creation du serveur
        int Port;

        // si il n'y pas d'arguments on prend 1234
        if(args.length == 0) {
            Port = 1234;
            startServer(Port);
        } else if(args.length == 1) {
            // port manuel
            Port = Integer.parseInt(args[0]);
            startServer(Port);
        } else if(args.length == 2) {
            // pair demande le peerHost et le port de host
            String peerHost = args[0];
            int peerPort = Integer.parseInt(args[1]);

            Socket peerSocket = new Socket(peerHost, peerPort);
            ClientHandlerPush peerHandler = new ClientHandlerPush(peerSocket);
            peerHandler.sendMessage("CONNECT");
            // lire le port assigné par le pair
            BufferedReader read = new BufferedReader(new InputStreamReader(peerSocket.getInputStream()));
            Port = -1;
            String response;
            while((response = read.readLine()) != null) {

                if(response.startsWith("PORT")) {
                    Port = Integer.parseInt(response.split(" ")[1]);
                    lastPeerPort = Port;
                    System.out.println("Port assigné par le pair : " + Port);
                    break;
                }
            }
            addPeer(peerHandler);
            new Thread(peerHandler).start();
            System.out.println("Connecté au pair : " + peerHost + ":" + peerPort);
            startServer(Port);
        }
        }

    private static void startServer(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur démarré sur le port : " + port);
            int clientCount = 1;

            while (true) {
                Socket clientSoc = serverSocket.accept();
                System.out.println("Client " + clientCount + " connecté: " + clientSoc.getInetAddress() + " sur le port " + clientSoc.getPort());

                ClientHandlerPush handler = new ClientHandlerPush(clientSoc);
                clients.add(handler);
                new Thread(handler).start();

                clientCount++;
            }
        } catch (SocketException e) {
            System.out.println("Client déconnecté brutalement !");
        }
    }

    // ajouter un serveur
    public static void addPeer(ClientHandlerPush peer) {
        peers.add(peer);
    }

    // retirer un serveur quand il se déconnecte
    public static void removePeer(ClientHandlerPush peer) {
        peers.remove(peer);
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

    // broadcast pour les clients et les serveurs
    public static void broadcast(String message, ClientHandlerPush handler) {
        synchronized (clients) {
            for(ClientHandlerPush client : clients) {
                    client.sendMessage(message);
            }
        }
        synchronized (peers) {
            for(ClientHandlerPush peer : peers) {
                if(peer != handler) {
                    peer.sendMessage(message);
                }
            }
        }
    }

    // pour récuperer le port du prochain serveur connecté
    public static int getNextPeerPort() {
        return ++lastPeerPort;
    }
}

