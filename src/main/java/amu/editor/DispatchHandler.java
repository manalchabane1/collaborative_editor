package amu.editor;

import java.io.*;
import java.net.Socket;

public class DispatchHandler implements Runnable {

    private final Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public DispatchHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            // flux de lecture / écriture avec le client (serveur ou client)
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            String request;

            // boucle principale : on traite les commandes reçues
            while ((request = in.readLine()) != null) {
                System.out.println("[DISPATCH] Request: " + request);

                String[] parts = request.split(" ");

                switch (parts[0]) {

                    // enregistrement d'un serveur
                    case "REGISTER":
                        if (parts.length != 3) {
                            out.println("ERR REGISTER usage: REGISTER host port");
                            break;
                        }

                        String host = parts[1];
                        int port = Integer.parseInt(parts[2]);

                        ServerDispatch.registerServer(host, port);
                        out.println("OK");
                        break;

                    // mise à jour de la charge d'un serveur
                    case "LOAD":
                        if (parts.length != 4) {
                            out.println("ERR LOAD usage: LOAD host port value");
                            break;
                        }

                        host = parts[1];
                        port = Integer.parseInt(parts[2]);
                        int load = Integer.parseInt(parts[3]);

                        ServerDispatch.updateLoad(host, port, load);
                        out.println("OK");
                        break;

                    // un client demande un serveur disponible
                    case "GET_SERVER":
                        ServerDispatch.ServerInfo best = ServerDispatch.chooseLeastLoadedServer();

                        if (best == null) {
                            out.println("ERR No server available");
                        } else {
                            out.println("SERVER " + best.host + " " + best.port);
                        }
                        break;

                    // commande inconnue
                    default:
                        out.println("ERR Unknown command");
                }
            }

        } catch (IOException e) {
            // connexion fermée (client ou serveur qui se déconnecte)
            System.out.println("[DISPATCH] Connection closed");
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}