package client;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main JavaFX application for the Piškvorky client.
 */
public class Client extends Application {
    private static final Logger log = LoggerFactory.getLogger(Client.class);

    private Stage primaryStage;
    private NetworkClient networkClient;

    // UI Elements
    private Scene loginScene;
    private Scene gameScene;
    private Label statusLabel;
    private Label timeLabel;
    private Button[][] boardButtons;
    private String mySymbol;
    private boolean isMyTurn = false;
    private Timeline timer;
    private int secondsRemaining = 60;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Piškvorky");

        buildLoginScene();
        buildGameScene();

        primaryStage.setScene(loginScene);
        primaryStage.setOnCloseRequest(e -> {
            if (networkClient != null) {
                networkClient.close();
            }
            Platform.exit();
            System.exit(0);
        });
        primaryStage.show();
    }

    private void buildLoginScene() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(20));
        vbox.setAlignment(Pos.CENTER);

        Label titleLabel = new Label("Připojení k serveru");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 18));

        TextField ipField = new TextField("127.0.0.1");
        ipField.setPromptText("IP Adresa");

        TextField portField = new TextField("8080");
        portField.setPromptText("Port");

        TextField nameField = new TextField();
        nameField.setPromptText("Přezdívka");

        TextField roomField = new TextField();
        roomField.setPromptText("Jméno místnosti");

        Button connectButton = new Button("Připojit a hrát");
        Label errorLabel = new Label();
        errorLabel.setTextFill(Color.RED);

        connectButton.setOnAction(e -> {
            try {
                String ip = ipField.getText();
                int port = Integer.parseInt(portField.getText());
                String name = nameField.getText();
                String room = roomField.getText();

                if (name.isEmpty() || room.isEmpty()) {
                    errorLabel.setText("Jméno a místnost nesmí být prázdné.");
                    return;
                }

                connectToServer(ip, port, name, room, errorLabel);

            } catch (NumberFormatException ex) {
                errorLabel.setText("Neplatný port.");
            }
        });

        vbox.getChildren().addAll(titleLabel, new Label("IP:"), ipField, new Label("Port:"), portField,
                new Label("Jméno:"), nameField, new Label("Místnost:"), roomField, connectButton, errorLabel);

        loginScene = new Scene(vbox, 300, 400);
    }

    private void connectToServer(String ip, int port, String name, String room, Label errorLabel) {
        try {
            networkClient = new NetworkClient(ip, port);
            networkClient.setOnMessageReceived(this::handleServerMessage);
            networkClient.setOnConnectionLost(ex -> {
                Platform.runLater(() -> {
                    showAlert("Spojení ztraceno", "Spojení se serverem bylo ukončeno.");
                    primaryStage.setScene(loginScene);
                });
            });
            networkClient.startListening();

            // Login sequence
            networkClient.sendUser(name);
            networkClient.sendJoin(room);

        } catch (Exception ex) {
            log.error("Failed to connect", ex);
            errorLabel.setText("Nepodařilo se připojit k serveru.");
        }
    }

    private void buildGameScene() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        statusLabel = new Label("Čekejte na soupeře...");
        statusLabel.setFont(Font.font("System", FontWeight.BOLD, 16));

        timeLabel = new Label("");
        timeLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        timeLabel.setTextFill(Color.DARKRED);

        VBox topBox = new VBox(5, statusLabel, timeLabel);
        topBox.setAlignment(Pos.CENTER);
        root.setTop(topBox);

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setHgap(2);
        grid.setVgap(2);
        grid.setPadding(new Insets(10));

        boardButtons = new Button[15][15];
        for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                Button btn = new Button("");
                btn.setPrefSize(40, 40);
                btn.setFont(Font.font("System", FontWeight.BOLD, 14));
                final int x = i;
                final int y = j;
                btn.setOnAction(e -> handleMoveClick(x, y));
                boardButtons[i][j] = btn;
                grid.add(btn, j, i); // GridPane is column, row (so y, x visually)
            }
        }
        root.setCenter(grid);

        Button leaveButton = new Button("Odejít");
        leaveButton.setOnAction(e -> {
            if (networkClient != null) {
                networkClient.close();
            }
            stopTimer();
            resetBoard();
            primaryStage.setScene(loginScene);
        });
        BorderPane.setAlignment(leaveButton, Pos.CENTER);
        root.setBottom(leaveButton);

        gameScene = new Scene(root, 650, 700);
    }

    private void handleMoveClick(int x, int y) {
        if (!isMyTurn) return;
        if (!boardButtons[x][y].getText().isEmpty()) return;

        networkClient.sendMove(x, y);
    }

    private void startTimer() {
        stopTimer();
        secondsRemaining = 60;
        updateTimeLabel();

        timer = new Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), event -> {
            secondsRemaining--;
            updateTimeLabel();
            if (secondsRemaining <= 0) {
                stopTimer();
            }
        }));
        timer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        timeLabel.setText("");
    }

    private void updateTimeLabel() {
        timeLabel.setText("Zbývající čas: " + secondsRemaining + " s");
    }

    private void handleServerMessage(String message) {
        log.debug("Server: {}", message);
        String[] parts = message.split(" ");
        String cmd = parts[0];

        Platform.runLater(() -> {
            switch (cmd) {
                case "OK":
                    if (parts.length > 1 && parts[1].equals("JOIN")) {
                        primaryStage.setScene(gameScene);
                    }
                    break;
                case "ERR":
                    showAlert("Chyba", message.substring(4));
                    if (primaryStage.getScene() == loginScene) {
                        if (networkClient != null) networkClient.close();
                    }
                    break;
                case "START":
                    mySymbol = parts[1];
                    statusLabel.setText("Hra začala! Jsi " + mySymbol + ". Čekejte...");
                    resetBoard();
                    startTimer();
                    break;
                case "TURN":
                    isMyTurn = true;
                    statusLabel.setText("Jste na tahu! (" + mySymbol + ")");
                    startTimer();
                    break;
                case "UPDATE":
                    int x = Integer.parseInt(parts[1]);
                    int y = Integer.parseInt(parts[2]);
                    String symbol = parts[3];
                    String state = parts[4];

                    boardButtons[x][y].setText(symbol);
                    if (symbol.equals("X")) {
                        boardButtons[x][y].setTextFill(Color.BLUE);
                    } else {
                        boardButtons[x][y].setTextFill(Color.RED);
                    }

                    if (state.equals("TURN")) {
                        isMyTurn = true;
                        statusLabel.setText("Jste na tahu! (" + mySymbol + ")");
                        startTimer();
                    } else if (state.equals("WAIT")) {
                        isMyTurn = false;
                        statusLabel.setText("Čekejte na soupeře...");
                        startTimer();
                    }
                    break;
                case "END":
                    String result = parts[1];
                    isMyTurn = false;
                    stopTimer();
                    if (result.equals("WIN")) {
                        statusLabel.setText("Konec hry! Vyhrál jsi!");
                        showAlert("Konec hry", "Gratulujeme, vyhrál jsi!");
                    } else if (result.equals("LOSE")) {
                        statusLabel.setText("Konec hry! Prohrál jsi.");
                        showAlert("Konec hry", "Bohužel, prohrál jsi.");
                    } else if (result.equals("DRAW")) {
                        statusLabel.setText("Konec hry! Remíza.");
                        showAlert("Konec hry", "Hra skončila remízou.");
                    } else if (result.equals("DISCONNECT")) {
                        statusLabel.setText("Soupeř se odpojil.");
                        showAlert("Konec hry", "Soupeř se odpojil ze hry.");
                    } else if (result.equals("TIMEOUT_WIN")) {
                        statusLabel.setText("Konec hry! Soupeři vypršel čas.");
                        showAlert("Konec hry", "Soupeři vypršel čas! Gratulujeme, vyhrál jsi.");
                    } else if (result.equals("TIMEOUT_LOSE")) {
                        statusLabel.setText("Konec hry! Vypršel ti čas.");
                        showAlert("Konec hry", "Vypršel ti čas. Bohužel, prohrál jsi.");
                    }
                    break;
            }
        });
    }

    private void resetBoard() {
        for (int i = 0; i < 15; i++) {
            for (int j = 0; j < 15; j++) {
                boardButtons[i][j].setText("");
            }
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
