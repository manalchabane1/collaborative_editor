package amu.editor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerDispatch {

    public static class ServerInfo {
        String host;
        int port;
        volatile int load;

        public ServerInfo(String host, int port) {
            this.host = host;
            this.port = port;
            this.load = 0;
        }
    }

    // map qui contient les serveurs connus du dispatch
    // clé = "host:port"
    private static final Map<String, ServerInfo> servers = new ConcurrentHashMap<>();

    /**
     * Enregistre un serveur dans la liste du dispatch.
     */
    public static void registerServer(String host, int port) {
        String key = host + ":" + port;
        servers.putIfAbsent(key, new ServerInfo(host, port));
        System.out.println("[DISPATCH] Registered server " + key);
    }

    /**
     * Met à jour la charge d'un serveur.
     */
    public static void updateLoad(String host, int port, int load) {
        String key = host + ":" + port;
        ServerInfo info = servers.get(key);

        if (info != null) {
            info.load = load;
            System.out.println("[DISPATCH] Load updated " + key + " -> " + load);
        }
    }

    /**
     * Choisit le serveur le moins chargé.
     */
    public static ServerInfo chooseLeastLoadedServer() {
        ServerInfo best = null;

        for (ServerInfo s : servers.values()) {
            if (best == null || s.load < best.load) {
                best = s;
            }
        }

        return best;
    }

    public static void main(String[] args) throws IOException {
        int port = 9000;

        // possibilité de choisir un autre port au lancement
        if (args.length >= 1) {
            port = Integer.parseInt(args[0]);
        }

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[DISPATCH] Started on port " + port);

            while (true) {
                // le dispatch accepte une connexion puis la confie à un handler
                Socket socket = serverSocket.accept();
                new Thread(new DispatchHandler(socket)).start();
            }
        }
    }
}