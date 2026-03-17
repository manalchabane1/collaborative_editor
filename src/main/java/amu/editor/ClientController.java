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
    private static final int Port = 1234;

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
            socket = new Socket(HOST, Port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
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
                }}
        } catch (IOException e) {
            throw new RuntimeException(e);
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
        if (selectedIndex == -1) {
            listView.getItems().add("(New Line)");
        } else {
            // new line added below selected line
            listView.getItems().add(selectedIndex+1, "(New Line)");
        }
        out.println("ADDL " + (selectedIndex + 1) + " (New Line)");
    }

    @FXML
    private void handleDeleteLine() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            listView.getItems().remove(selectedIndex);
        }
        out.println("RMVL " + (selectedIndex+1));
    }

    @FXML
    private void handleTextFieldUpdate() {
        int selectedIndex = listView.getSelectionModel().getSelectedIndex();
        if (selectedIndex != -1) {
            listView.getItems().set(selectedIndex, textField.getText());
        }
        out.println("MDFL " + (selectedIndex + 1) + " " + textField.getText());
    }

    @FXML
    private void  handleRefresh() {
        out.println("GETD");
    }
    }

