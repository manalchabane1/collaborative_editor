package amu.editor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;

public class ClientHandler implements  Runnable {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public ClientHandler(Socket socket) throws IOException {
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try {
            // envoie le document dés la connexion
            sendDocument(ServerCentral.document);

            String requete;

            while((requete = in.readLine()) != null) {
                // la requete a 3 parties
                System.out.println("le serveur a recu la requete : " + requete);
                String[] parts = requete.split(" ", 3);

                // la premiere partie c'est elle qui va déterminé quelle opération (un mot clé)
                // on fait un broadcast a chaque modification
                switch (parts[0]) {
                    case "GETD":
                        sendDocument(ServerCentral.document);
                        break;

                    case "GETL":
                        if(parts.length < 2) {
                            out.println("ERRL GETL USAGE : GETL i");
                            break;
                        }
                        try {
                            int i = Integer.parseInt(parts[1]);
                            // on manipule toujours le fichier a l'aide de synchronized pour eviter les concurrences
                            synchronized(ServerCentral.document) {
                                if(i < 1 || i > ServerCentral.document.size()) {
                                    out.println("ERRL, le numéro " + i + "est invalide");
                                    break;
                                }
                                // i-1 parce que le get commance par 0
                                out.println("LINE " + i + " " + ServerCentral.document.get(i-1));
                            }} catch(NumberFormatException e) {
                               out.println("ERRL Numéro de ligne invalide : " + parts[1]);
                        }
                        break;

                    case "ADDL":
                        if(parts.length < 3) {
                            out.println("ERRL ADDL : USAGE ADDL i texte");
                            break;
                        }
                        try {
                            int indexAdd = Integer.parseInt(parts[1]);
                            synchronized (ServerCentral.document) {
                                ServerCentral.document.add(indexAdd, parts[2]);
                            }
                            ServerCentral.broadcastDocument();
                        } catch(NumberFormatException e) {
                            out.println("ERRL Numéro de ligne invalide : " + parts[1]);
                        }
                        break;

                    case "RMVL" :
                        if(parts.length < 2) {
                            out.println("ERRL : USAGE RMVL i");
                            break;
                        }
                        try {
                            int indexDel = Integer.parseInt(parts[1]);
                            synchronized (ServerCentral.document) {
                                if (indexDel < 1 || indexDel > ServerCentral.document.size()) {
                                    out.println("ERRL  le numéro " + indexDel + "est invalide ");
                                    break;
                                }
                                ServerCentral.document.remove(indexDel - 1);
                            }
                            ServerCentral.broadcastDocument();
                        } catch(NumberFormatException e) {
                            out.println("ERRL Numéro de la ligne invalide : " + parts[1]);
                        }
                        break;

                    case  "MDFL" :
                        if(parts.length < 3) {
                            out.println("ERROR : USAGE MDFL i texte");
                            break;
                        }
                        try {
                            int index = Integer.parseInt(parts[1]);
                            synchronized (ServerCentral.document) {
                                if (index < 1 || index > ServerCentral.document.size()) {
                                    out.println("ERRL, le numéro " + index + "est invalide ");
                                    break;
                                }
                                ServerCentral.document.set(index - 1, parts[2]);
                            }
                            ServerCentral.broadcastDocument();
                        } catch(NumberFormatException e) {
                            out.println("ERRL Numéro de ligne invalide : " + parts[1]);
                        }
                        break;

                    default:
                        out.println("ERRL Commande inconnue : " + requete);
                }
            }
        } catch(Exception e){
            System.out.println("Client déconnecté");
        }
    }

    public void sendDocument(List<String> document) {
        synchronized (document) {
            for (int i = 0; i < document.size(); i++) {
                out.println("LINE " + (i + 1) + " " + document.get(i));
            }
            out.println("DONE");
            out.flush();
        }
    }
}
