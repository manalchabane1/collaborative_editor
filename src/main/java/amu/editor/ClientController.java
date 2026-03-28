package amu.editor;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;


public class ClientController {

    private static final String HOST = "localhost";
    private static final int DEFAULT_PORT = Integer.parseInt(System.getProperty("port", "1234"));

    @FXML
    private ListView<String> listView;

    @FXML
    private TextField textField;
    @FXML
    private MenuItem deleteLineMenuItem;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    @FXML
    public void initialize() {
        try {
            socket = new Socket(HOST, DEFAULT_PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            System.out.println("Connecté au serveur :" + DEFAULT_PORT);
        } catch (IOException e) {
            System.err.println("Impossible de se connecter au serveur : " + e.getMessage());
            return;
        }

        handleRefresh(); // get last version of the document

        new Thread(() -> {
            try {
                List<String> buffer = new ArrayList<>();
                String line;

                while ((line = in.readLine()) != null) {
                    // Task one
                    if(line.startsWith("LINE")) {
                        // le contenu commence aprés la colonne ou l'index 6
                        String content = line.substring(line.indexOf(' ', 5) + 1);
                        buffer.add(content);
                        } else if(line.equals("DONE")) {
                    List<String> S = new ArrayList<>(buffer);
                    Platform.runLater(() -> {
                        listView.getItems().setAll(S);
                    });
                    buffer.clear();
                    //tache 2 ajout d'une ligne recu depuis le serveur
                } else if  (line.startsWith("ADDL")){
                        String[] parts = line.split(" ", 3);
                        int index = Integer.parseInt(parts[1]);
                        String text = parts[2];

                        System.out.println("Ajout reçu : ligne " + index);
                        Platform.runLater(() -> {
                            listView.getItems().add(index - 1, text);
                        });
                        //tache 2 suppression dune ligne
                    } else if (line.startsWith("RMVL")){
                        String[] parts = line.split(" ", 2);
                        int index = Integer.parseInt(parts[1]);

                        System.out.println("Ligne supprimée : " + index);
                        Platform.runLater(() -> {
                            if (index >= 1 && index <= listView.getItems().size()){
                                listView.getItems().remove(index - 1);
                            }
                        });
                        //task 2 modification d'une ligne recu
                    } else if (line.startsWith("MDFL")){
                        String[] parts = line.split(" ", 3);
                        int index = Integer.parseInt(parts[1]);
                        String text = parts[2];

                        System.out.println("Ligne modifiée : " + index + " -> " + text);
                        Platform.runLater(() -> {
                            if (index >= 1 && index <= listView.getItems().size()){
                                listView.getItems().set(index - 1, text);
                            }
                        });
                    } else if (line.startsWith("ERRL")){
                        System.err.println("Erreur serveur :" + line);
                    }
                }
        } catch (IOException e) {
                System.err.println("Connexion interrompue : " + e.getMessage());
        }
    }).start();

        // Activate "Delete Line" option when a line is selected
        listView.getSelectionModel().selectedItemProperty().addListener((observableValue, string, newValue) -> {
            deleteLineMenuItem.setDisable(newValue == null);

            // For editing selected line
            if (newValue != null) {
                textField.setText(newValue);
            }
        });
    }

    @FXML
    private void handleAddLine() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        // tache 1
//        if (selectedIndex == -1) {
//            listView.getItems().add("(New Line)");
//        } else {
//            // new line added below selected line
//            listView.getItems().add(selectedIndex+1, "(New Line)");
//        }
        // tache 2
        int position;
        if (selectedIndex == -1) {
            // ajout à la fin
            position = listView.getItems().size() + 1;
        } else {
            // ajout juste en dessous de la ligne sélectionnée
            position = selectedIndex + 2;
        }
        // tache1
//      out.println("ADDL " + (selectedIndex + 1) + " (New Line)");
        //tache 2
        out.println("ADDL " + position + " (New Line)");
    }

    @FXML
    private void handleDeleteLine() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            //tache 1
//            listView.getItems().remove(selectedIndex);
            //tache 2
            out.println("RMVL " + (selectedIndex + 1));
        }
//        out.println("RMVL " + (selectedIndex+1));
    }

    @FXML
    private void handleTextFieldUpdate() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            //tache 1
//            listView.getItems().set(selectedIndex, textField.getText());
            //tache2
            out.println("MDFL " + (selectedIndex + 1) + " " + textField.getText());
        }
//        out.println("MDFL " + (selectedIndex + 1) + " " + textField.getText());
    }

    @FXML
    private void  handleRefresh() {
        out.println("GETD");
    }
}

