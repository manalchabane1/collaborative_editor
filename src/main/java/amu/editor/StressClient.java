package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;

public class StressClient implements Runnable {

    private final String dispatchHost;
    private final int dispatchPort;
    private final int operationsCount;
    private final int clientId;
    private final List<Long> latenciesNs;

    public StressClient(String dispatchHost, int dispatchPort,
                        int operationsCount, int clientId,
                        List<Long> latenciesNs) {
        this.dispatchHost = dispatchHost;
        this.dispatchPort = dispatchPort;
        this.operationsCount = operationsCount;
        this.clientId = clientId;
        this.latenciesNs = latenciesNs;
    }

    /**
     * Le client demande d'abord au dispatch
     * à quel serveur il doit se connecter.
     */
    private Socket connectViaDispatch() throws IOException {
        try (Socket dispatchSocket = new Socket(dispatchHost, dispatchPort);
             PrintWriter dispatchOut = new PrintWriter(dispatchSocket.getOutputStream(), true);
             BufferedReader dispatchIn = new BufferedReader(new InputStreamReader(dispatchSocket.getInputStream()))) {

            // demande d'un serveur disponible
            dispatchOut.println("GET_SERVER");
            String response = dispatchIn.readLine();

            // vérifie que la réponse du dispatch est correcte
            if (response == null || !response.startsWith("SERVER ")) {
                throw new IOException("Réponse invalide du dispatch : " + response);
            }

            String[] parts = response.split(" ");
            String serverHost = parts[1];
            int serverPort = Integer.parseInt(parts[2]);

            System.out.println("[CLIENT " + clientId + "] serveur choisi : " + serverHost + ":" + serverPort);

            // connexion finale au serveur donné par le dispatch
            return new Socket(serverHost, serverPort);
        }
    }

    @Override
    public void run() {
        try (Socket socket = connectViaDispatch();
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            // on demande d'abord le document complet
            out.println("GETD");
            // puis on lit le document initial jusqu'à DONE
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("DONE")) {
                    break;
                }
            }

            // chaque client envoie plusieurs opérations ADDL
            for (int i = 0; i < operationsCount; i++) {

                // texte unique pour reconnaître la bonne opération au retour
                String uniqueText = "client" + clientId + "_op" + i + "_" + System.nanoTime();

                long start = System.nanoTime();
                out.println("ADDL 1 " + uniqueText);

                boolean received = false;

                // on attend que l'opération revienne au client
                while ((line = in.readLine()) != null) {
                    if (line.startsWith("ADDL ")) {
                        String[] parts = line.split(" ", 3);

                        // si c'est bien notre opération, on mesure la latence
                        if (parts.length >= 3 && uniqueText.equals(parts[2])) {
                            long end = System.nanoTime();

                            synchronized (latenciesNs) {
                                latenciesNs.add(end - start);
                            }

                            received = true;
                            break;
                        }
                    }
                }

                // si on ne reçoit jamais le retour, on arrête ce client
                if (!received) {
                    System.out.println("[CLIENT " + clientId + "] opération non confirmée : " + uniqueText);
                    break;
                }
            }

        } catch (IOException e) {
            System.out.println("[CLIENT " + clientId + "] erreur : " + e.getMessage());
        }
    }
}