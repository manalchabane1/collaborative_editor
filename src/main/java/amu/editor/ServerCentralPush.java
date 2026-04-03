//Taches précédentes
/*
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


 */
package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ServerCentralPush {

    // Document partagé, accès synchronisé
    static List<String> document = Collections.synchronizedList(new ArrayList<>());

    // Liste des clients ordinaires connectés à CE serveur
    private static List<ClientHandlerPush> clients = Collections.synchronizedList(new ArrayList<>());

    // Liste des connexions vers d'autres serveurs pairs (ou vers le maître)
    private static List<ClientHandlerPush> peers = Collections.synchronizedList(new ArrayList<>());

    // Indique si ce serveur est le maître
    static boolean isMaster = false;
    static String selfHost;
    static int selfPort;
    static String masterHost;
    static int masterPort;

    // Instance du maître (non-null uniquement si isMaster == true)
    static Master master = null;

    static String dispatchHost = "127.0.0.1";
    static int dispatchPort = 9000;

    // Référence directe vers la connexion au maître
    // pour que forwardToMaster envoie uniquement au maître, pas à tous les pairs
    private static ClientHandlerPush masterHandler = null;

    public static void main(String[] args) throws IOException {
        // Usage : java amu.editor.ServerCentralPush <selfHost> <selfPort>
        // Le fichier peers.cfg doit être présent dans src/amu/editor/
        if (args.length < 2) {
            System.out.println("Usage : java amu.editor.ServerCentralPush <selfHost> <selfPort>");
            return;
        }

        selfHost = args[0];
        selfPort = Integer.parseInt(args[1]);

        // Lecture de la configuration (maître + pairs)
        loadConfig();

        // Détermine si ce serveur est le maître
        isMaster = selfHost.equals(masterHost) && selfPort == masterPort;

        if (isMaster) {
            master = new Master();
            System.out.println("Ce serveur est le MAITRE.");
        } else {
            System.out.println("Ce serveur n'est pas maître. Connexion au maître...");
            connectToMaster();
        }

        // tache 6
        registerToDispatch();
        startLoadReporter();

        startServer(selfPort);
    }

    /**
     * Lit peers.cfg depuis le classpath (package amu/editor/).
     * Format attendu :
     *   master = adresseIP port
     *   peer = adresseIP port
     *   ...
     * Les lignes "peer" sont parsées mais non utilisées
     * pour l'instant (connexion uniquement vers le maître).
     */
    private static void loadConfig() throws IOException {
        var stream = ServerCentralPush.class.getResourceAsStream("/amu/editor/peers.cfg");

        if (stream == null) {
            throw new IOException("Impossible de trouver peers.cfg dans le package amu.editor");
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
        String line;

        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("master")) {
                // Ligne maître : "master = IP port"
                String[] parts = line.split("=");
                String[] values = parts[1].trim().split("\\s+");
                masterHost = values[0];
                masterPort = Integer.parseInt(values[1]);
            }
            // Les lignes "peer = ..." sont ignorées pour l'instant
            // (la fédération ne se connecte qu'au maître)
        }

        reader.close();
    }

    /**
     * Établit la connexion vers le maître et stocke le handler
     * dans masterHandler pour pouvoir lui envoyer des PROP directement.
     */
    private static void connectToMaster() throws IOException {
        Socket masterSocket = new Socket(masterHost, masterPort);
        ClientHandlerPush handler = new ClientHandlerPush(masterSocket);

        // Marque ce handler comme pair avant de démarrer son thread
        handler.setPeer(true);
        addPeer(handler);

        // On mémorise la référence directe vers le maître
        masterHandler = handler;

        // Annonce au maître qu'on est un pair
        handler.sendMessage("PEER " + selfHost + " " + selfPort);
        new Thread(handler).start();

        System.out.println("Connecté au maître : " + masterHost + ":" + masterPort);
    }

    private static void startServer(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur démarré sur le port : " + port);
            int clientCount = 1;

            while (true) {
                Socket clientSoc = serverSocket.accept();
                System.out.println("Connexion " + clientCount + " : "
                        + clientSoc.getInetAddress() + " sur le port " + clientSoc.getPort());

                ClientHandlerPush handler = new ClientHandlerPush(clientSoc);
                new Thread(handler).start();
                clientCount++;
            }
        } catch (SocketException e) {
            System.out.println("Serveur arrêté.");
        }
    }

    // Gestion clients / pairs

    public static void addClient(ClientHandlerPush handler) {
        if (!clients.contains(handler)) {
            clients.add(handler);
        }
    }

    public static void addPeer(ClientHandlerPush peer) {
        if (!peers.contains(peer)) {
            peers.add(peer);
        }
    }

    public static void removePeer(ClientHandlerPush peer) {
        peers.remove(peer);
        // Si le maître se déconnecte, on réinitialise la référence directe
        if (peer == masterHandler) {
            masterHandler = null;
        }
    }

    public static void removeClient(ClientHandlerPush handler) {
        clients.remove(handler);
    }

    // Envoi du document complet

    public static void sendFullDocument(ClientHandlerPush client) {
        synchronized (document) {
            for (int i = 0; i < document.size(); i++) {
                client.sendMessage("LINE " + (i + 1) + " " + document.get(i));
            }
            client.sendMessage("DONE");
        }
    }

    // Application locale d'une opération

    public static void applyOperation(String operation) {
        String[] parts = operation.split(" ", 3);

        switch (parts[0]) {
            case "ADDL":
                synchronized (document) {
                    int index = Integer.parseInt(parts[1]);
                    if (index >= 1 && index <= document.size() + 1) {
                        document.add(index - 1, parts[2]);
                    }
                }
                break;

            case "RMVL":
                synchronized (document) {
                    int index = Integer.parseInt(parts[1]);
                    if (index >= 1 && index <= document.size()) {
                        document.remove(index - 1);
                    }
                }
                break;

            case "MDFL":
                synchronized (document) {
                    int index = Integer.parseInt(parts[1]);
                    if (index >= 1 && index <= document.size()) {
                        document.set(index - 1, parts[2]);
                    }
                }
                break;

            default:
                System.out.println("Opération inconnue : " + operation);
        }
    }

    // Diffusion d'un commit validé par le maître

    public static void broadcastCommit(String operation) {
        // Les clients locaux reçoivent l'opération brute (ADDL / RMVL / MDFL)
        notifyLocalClients(operation);

        // Les serveurs pairs reçoivent "COMMIT <opération>"
        synchronized (peers) {
            for (ClientHandlerPush peer : peers) {
                peer.sendMessage("COMMIT " + operation);
            }
        }
    }

    // Notification des clients locaux

    public static void notifyLocalClients(String operation) {
        synchronized (clients) {
            for (ClientHandlerPush client : clients) {
                client.sendMessage(operation);
            }
        }
    }

    // Transfert d'une proposition vers le maître
    // On envoie uniquement au masterHandler, pas à tous les pairs

    public static void forwardToMaster(String operation) {
        if (masterHandler != null) {
            masterHandler.sendMessage("PROP " + operation);
        } else {
            System.out.println("Impossible de transférer au maître : connexion perdue.");
        }
    }

    //tache 6
    private static void registerToDispatch() {
        try (Socket socket = new Socket(dispatchHost, dispatchPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println("REGISTER " + selfHost + " " + selfPort);
            System.out.println("[SERVER " + selfPort + "] dispatch reply: " + in.readLine());

        } catch (IOException e) {
            System.out.println("[SERVER " + selfPort + "] impossible de s'enregistrer auprès du dispatch");
        }

    }

    public static int getClientCount() {
        synchronized (clients) {
            return clients.size();
        }
    }
    private static void startLoadReporter() {
        Thread t = new Thread(() -> {
            while (true) {
                try (Socket socket = new Socket(dispatchHost, dispatchPort);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                    out.println("LOAD " + selfHost + " " + selfPort + " " + getClientCount());
                    in.readLine(); // consume OK

                    Thread.sleep(1000);

                } catch (Exception e) {
                    System.out.println("[SERVER " + selfPort + "] dispatch indisponible pour LOAD");
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ignored) {}
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }
}