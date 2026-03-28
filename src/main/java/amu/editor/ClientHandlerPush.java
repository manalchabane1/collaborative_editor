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
