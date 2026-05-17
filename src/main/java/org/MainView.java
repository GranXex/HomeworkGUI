package org;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;
import org.FileSignature;

import java.io.*;
import java.nio.file.*;
import java.util.List;

public class MainView {

    private final Stage stage;

    // UI components updated after detection
    private Label resultIconLabel;
    private Label resultTypeLabel;
    private Label resultDescLabel;
    private Label signatureValueLabel;
    private TextArea hexDumpArea;
    private TextArea rawBytesArea;
    private Label fileNameLabel;
    private Label fileSizeLabel;
    private Label dropLabel;
    private StackPane dropZone;
    private VBox resultCard;
    private ProgressBar scanBar;
    private Label scanLabel;

    // Signature table rows (colored strips)
    private HBox[] tableRows;

    public MainView(Stage stage) {
        this.stage = stage;
    }

    public void show() {
        stage.setTitle("HexID — Binary File Signature Detector");
        stage.setMinWidth(900);
        stage.setMinHeight(720);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #0D0D14;");

        root.setTop(buildHeader());
        root.setCenter(buildCenter());
        root.setBottom(buildFooter());

        Scene scene = new Scene(root, 1100, 780);
        scene.setFill(Color.web("#0D0D14"));
        stage.setScene(scene);
        stage.show();

        // Enable drag-and-drop
        enableDragAndDrop(scene);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Header
    // ─────────────────────────────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 28, 18, 28));
        header.setStyle("-fx-background-color: #13131F; -fx-border-color: #1E1E30; -fx-border-width: 0 0 1 0;");

        // Hex "logo" badge
        StackPane badge = new StackPane();
        Rectangle badgeRect = new Rectangle(42, 42);
        badgeRect.setArcWidth(10); badgeRect.setArcHeight(10);
        badgeRect.setFill(Color.web("#5E5EFF"));
        Label badgeTxt = new Label("HX");
        badgeTxt.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");
        badge.getChildren().addAll(badgeRect, badgeTxt);

        // Title
        VBox titleBox = new VBox(1);
        Label title = new Label("HexID");
        title.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #C8C8FF;");
        Label subtitle = new Label("Binary File Signature Detector");
        subtitle.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-text-fill: #5555AA;");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Open file button
        Button openBtn = styledButton("📂  Open File", "#5E5EFF", "#3E3ECC");
        openBtn.setOnAction(e -> openFileChooser());

        header.getChildren().addAll(badge, titleBox, spacer, openBtn);
        return header;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Center layout
    // ─────────────────────────────────────────────────────────────────────────
    private HBox buildCenter() {
        HBox center = new HBox(0);
        center.setFillHeight(true);

        VBox leftPanel  = buildLeftPanel();
        VBox rightPanel = buildRightPanel();

        HBox.setHgrow(leftPanel, Priority.SOMETIMES);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        // Divider
        Region divider = new Region();
        divider.setPrefWidth(1);
        divider.setStyle("-fx-background-color: #1E1E30;");

        center.getChildren().addAll(leftPanel, divider, rightPanel);
        return center;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Left panel: drop zone + signature reference table
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildLeftPanel() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.setPrefWidth(370);
        panel.setStyle("-fx-background-color: #0D0D14;");

        panel.getChildren().addAll(
                buildDropZone(),
                buildScanProgress(),
                buildSignatureTable()
        );
        return panel;
    }

    private StackPane buildDropZone() {
        dropZone = new StackPane();
        dropZone.setPrefHeight(170);
        dropZone.setStyle(dropZoneStyle(false));
        dropZone.setCursor(javafx.scene.Cursor.HAND);

        VBox inner = new VBox(8);
        inner.setAlignment(Pos.CENTER);

        Label iconLbl = new Label("⬇");
        iconLbl.setStyle("-fx-font-size: 36px;");

        dropLabel = new Label("Drop file here");
        dropLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 13px; -fx-text-fill: #5555AA;");

        Label subLbl = new Label("or click to browse");
        subLbl.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 10px; -fx-text-fill: #3A3A66;");

        inner.getChildren().addAll(iconLbl, dropLabel, subLbl);
        dropZone.getChildren().add(inner);

        // Pulse animation
        FadeTransition pulse = new FadeTransition(Duration.seconds(2), dropZone);
        pulse.setFromValue(0.7);
        pulse.setToValue(1.0);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();

        dropZone.setOnMouseClicked(e -> openFileChooser());

        return dropZone;
    }

    private VBox buildScanProgress() {
        VBox box = new VBox(6);

        scanLabel = new Label("Awaiting file...");
        scanLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 10px; -fx-text-fill: #3A3A66;");

        scanBar = new ProgressBar(0);
        scanBar.setPrefWidth(Double.MAX_VALUE);
        scanBar.setStyle("-fx-accent: #5E5EFF; -fx-background-color: #1A1A2E; -fx-background-radius: 4; -fx-pref-height: 6px;");

        box.getChildren().addAll(scanLabel, scanBar);
        return box;
    }

    private VBox buildSignatureTable() {
        VBox box = new VBox(6);

        Label title = new Label("KNOWN SIGNATURES");
        title.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #5555AA; -fx-padding: 8 0 4 0;");

        box.getChildren().add(title);

        List<String[]> sigs = FileSignature.getSignatureTable();
        String[] colors = {"#E74C3C","#27AE60","#F39C12","#9B59B6","#8E44AD","#1ABC9C"};
        tableRows = new HBox[sigs.size()];

        for (int i = 0; i < sigs.size(); i++) {
            String[] sig = sigs.get(i);
            String color = colors[i];

            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8, 12, 8, 12));
            row.setStyle("-fx-background-color: #13131F; -fx-background-radius: 6; -fx-border-color: #1E1E30; -fx-border-radius: 6; -fx-border-width: 1;");

            // Color strip
            Rectangle strip = new Rectangle(4, 36);
            strip.setArcWidth(4); strip.setArcHeight(4);
            strip.setFill(Color.web(color));

            VBox info = new VBox(2);
            Label typeLbl = new Label(sig[0]);
            typeLbl.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #C8C8FF;");
            Label hexLbl = new Label(sig[1]);
            hexLbl.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #5E5EFF;");
            Label asciiLbl = new Label("ASCII: " + sig[3] + (sig[2].equals("0") ? "" : "  @offset " + sig[2]));
            asciiLbl.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #4A4A7A;");
            info.getChildren().addAll(typeLbl, hexLbl, asciiLbl);

            row.getChildren().addAll(strip, info);
            tableRows[i] = row;
            box.getChildren().add(row);
        }

        return box;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Right panel: result card + hex dump
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildRightPanel() {

        VBox panel = new VBox(14);

        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-background-color:#0D0D14;");

        VBox hexPanel =
                buildHexDumpPanel();

        panel.getChildren().addAll(
                buildResultCard(),
                hexPanel
        );

        VBox.setVgrow(
                hexPanel,
                Priority.ALWAYS
        );

        return panel;
    }

    private VBox buildResultCard() {
        resultCard = new VBox(10);
        resultCard.setPadding(new Insets(20));
        resultCard.setStyle("-fx-background-color: #13131F; -fx-background-radius: 10; -fx-border-color: #1E1E30; -fx-border-radius: 10; -fx-border-width: 1;");

        // File info row
        HBox fileInfo = new HBox(16);
        fileInfo.setAlignment(Pos.CENTER_LEFT);

        VBox nameBox = new VBox(2);
        Label fileNameStatic = new Label("FILE");
        fileNameStatic.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #3A3A66;");
        fileNameLabel = new Label("No file loaded");
        fileNameLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px; -fx-text-fill: #8888CC;");
        nameBox.getChildren().addAll(fileNameStatic, fileNameLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox sizeBox = new VBox(2);
        Label fileSizeStatic = new Label("SIZE");
        fileSizeStatic.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #3A3A66;");
        fileSizeLabel = new Label("—");
        fileSizeLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px; -fx-text-fill: #8888CC;");
        sizeBox.getChildren().addAll(fileSizeStatic, fileSizeLabel);

        fileInfo.getChildren().addAll(nameBox, spacer, sizeBox);

        // Divider
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #1E1E30;");

        // Detection result row
        HBox detectionRow = new HBox(16);
        detectionRow.setAlignment(Pos.CENTER_LEFT);

        resultIconLabel = new Label("🔍");
        resultIconLabel.setStyle("-fx-font-size: 36px;");

        VBox detailBox = new VBox(4);
        resultTypeLabel = new Label("Waiting for file...");
        resultTypeLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #3A3A66;");
        resultDescLabel = new Label("Drop or open a binary file to analyze its magic bytes.");
        resultDescLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 10px; -fx-text-fill: #3A3A66; -fx-wrap-text: true;");
        resultDescLabel.setMaxWidth(500);
        detailBox.getChildren().addAll(resultTypeLabel, resultDescLabel);

        detectionRow.getChildren().addAll(resultIconLabel, detailBox);

        // Signature match row
        HBox sigRow = new HBox(8);
        sigRow.setAlignment(Pos.CENTER_LEFT);
        Label sigStatic = new Label("MATCHED SIGNATURE:");
        sigStatic.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #3A3A66;");
        signatureValueLabel = new Label("—");
        signatureValueLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-text-fill: #5E5EFF; -fx-font-weight: bold;");
        sigRow.getChildren().addAll(sigStatic, signatureValueLabel);

        resultCard.getChildren().addAll(fileInfo, sep, detectionRow, sigRow);
        return resultCard;
    }

    private VBox buildHexDumpPanel() {
        VBox box = new VBox(8);
        VBox.setVgrow(box, Priority.ALWAYS);

        // Tab-like header
        HBox tabs = new HBox(0);
        Button hexTab = tabButton("HEX DUMP", true);
        Button rawTab = tabButton("RAW BYTES", false);

        StackPane hexPane  = buildHexPane();
        StackPane rawPane  = buildRawPane();
        rawPane.setVisible(false);

        hexTab.setOnAction(e -> {
            hexPane.setVisible(true);  rawPane.setVisible(false);
            hexTab.setStyle(tabStyle(true));  rawTab.setStyle(tabStyle(false));
        });
        rawTab.setOnAction(e -> {
            hexPane.setVisible(false); rawPane.setVisible(true);
            rawTab.setStyle(tabStyle(true));  hexTab.setStyle(tabStyle(false));
        });

        tabs.getChildren().addAll(hexTab, rawTab);

        StackPane content = new StackPane(hexPane, rawPane);
        VBox.setVgrow(content, Priority.ALWAYS);

        box.getChildren().addAll(tabs, content);
        return box;
    }

    private StackPane buildHexPane() {
        StackPane pane = new StackPane();
        VBox.setVgrow(pane, Priority.ALWAYS);

        hexDumpArea = new TextArea("// Hex dump will appear here after loading a file...\n");
        hexDumpArea.setEditable(false);
        hexDumpArea.setStyle(
                "-fx-font-family: 'Courier New'; -fx-font-size: 11px; " +
                "-fx-text-fill: #7777CC; -fx-control-inner-background: #0A0A10; " +
                "-fx-background-color: #0A0A10; -fx-border-color: #1E1E30; " +
                "-fx-border-radius: 0 6 6 6; -fx-background-radius: 0 6 6 6;"
        );
        hexDumpArea.setPrefHeight(300);

        pane.getChildren().add(hexDumpArea);
        return pane;
    }

    private StackPane buildRawPane() {
        StackPane pane = new StackPane();

        rawBytesArea = new TextArea("// Raw bytes (space-separated hex) will appear here...\n");
        rawBytesArea.setEditable(false);
        rawBytesArea.setWrapText(true);
        rawBytesArea.setStyle(
                "-fx-font-family: 'Courier New'; -fx-font-size: 11px; " +
                "-fx-text-fill: #5E5EFF; -fx-control-inner-background: #0A0A10; " +
                "-fx-background-color: #0A0A10; -fx-border-color: #1E1E30; " +
                "-fx-border-radius: 0 6 6 6; -fx-background-radius: 0 6 6 6;"
        );
        rawBytesArea.setPrefHeight(300);

        pane.getChildren().add(rawBytesArea);
        return pane;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Footer
    // ─────────────────────────────────────────────────────────────────────────
    private HBox buildFooter() {
        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(8));
        footer.setStyle("-fx-background-color: #0A0A10; -fx-border-color: #1A1A2E; -fx-border-width: 1 0 0 0;");

        Label lbl = new Label("HexID v1.0  ·  Reads first 64 bytes  ·  Supports: PDF · PNG · JPEG · ZIP · DOCX · XLSX · JAR · MP4 · GIF");
        lbl.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 9px; -fx-text-fill: #2A2A4A;");
        footer.getChildren().add(lbl);
        return footer;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Drag and Drop
    // ─────────────────────────────────────────────────────────────────────────
    private void enableDragAndDrop(Scene scene) {
        scene.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(javafx.scene.input.TransferMode.COPY);
                dropZone.setStyle(dropZoneStyle(true));
                dropLabel.setText("Release to analyze");
            }
            event.consume();
        });

        scene.setOnDragExited(event -> {
            dropZone.setStyle(dropZoneStyle(false));
            dropLabel.setText("Drop file here");
        });

        scene.setOnDragDropped(event -> {
            dropZone.setStyle(dropZoneStyle(false));
            dropLabel.setText("Drop file here");
            var db = event.getDragboard();
            if (db.hasFiles() && !db.getFiles().isEmpty()) {
                processFile(db.getFiles().get(0));
            }
            event.setDropCompleted(true);
            event.consume();
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // File processing
    // ─────────────────────────────────────────────────────────────────────────
    private void openFileChooser() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select a binary file to analyze");
        File file = chooser.showOpenDialog(stage);
        if (file != null) processFile(file);
    }

    private void processFile(File file) {
        // Animate progress
        scanLabel.setText("Scanning: " + file.getName());
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,      new KeyValue(scanBar.progressProperty(), 0)),
                new KeyFrame(Duration.millis(400), new KeyValue(scanBar.progressProperty(), 1))
        );
        timeline.setOnFinished(e -> analyzeAndDisplay(file));
        timeline.play();
    }

    private void analyzeAndDisplay(File file) {
        try {
            // Read first 256 bytes (enough for detection + decent dump)
            byte[] bytes = readBytes(file,2048);
            FileSignature.DetectionResult result = FileSignature.detect(bytes);

            Platform.runLater(() -> updateUI(file, result));

        } catch (IOException ex) {
            Platform.runLater(() -> showError(ex.getMessage()));
        }
    }

    private byte[] readBytes(File file, int maxBytes) throws IOException {
        try (InputStream is = new FileInputStream(file)) {
            byte[] buf = new byte[maxBytes];
            int read = is.read(buf);
            if (read < 0) return new byte[0];
            return java.util.Arrays.copyOf(buf, read);
        }
    }

    private void updateUI(File file, FileSignature.DetectionResult result) {
        FileSignature.FileType ft = result.fileType;

        // File info
        fileNameLabel.setText(file.getName());
        fileSizeLabel.setText(humanSize(file.length()));

        // Result card style
        resultCard.setStyle(
                "-fx-background-color: #13131F; -fx-background-radius: 10; " +
                "-fx-border-color: " + ft.color + "; -fx-border-radius: 10; -fx-border-width: 2;"
        );

        // Icon & labels
        resultIconLabel.setText(ft.icon);
        resultTypeLabel.setText(ft.displayName);
        resultTypeLabel.setStyle(
                "-fx-font-family: 'Courier New'; -fx-font-size: 18px; -fx-font-weight: bold; " +
                "-fx-text-fill: " + ft.color + ";"
        );
        resultDescLabel.setText(result.description);
        resultDescLabel.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 10px; -fx-text-fill: #8888CC; -fx-wrap-text: true;");
        signatureValueLabel.setText(result.matchedSignature);
        signatureValueLabel.setStyle(
                "-fx-font-family: 'Courier New'; -fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + ft.color + ";"
        );

        // Hex dump
        hexDumpArea.setText(result.hexDump);

        // Raw bytes
        StringBuilder raw = new StringBuilder();
        for (int i = 0; i < result.rawBytes.length; i++) {
            raw.append(String.format("%02X", result.rawBytes[i]));
            if (i < result.rawBytes.length - 1) raw.append(" ");
            if ((i + 1) % 32 == 0) raw.append("\n");
        }
        rawBytesArea.setText(raw.toString());

        // Highlight matching row in signature table
        highlightTableRow(ft);

        // Progress reset
        scanLabel.setText("✔  Analysis complete — " + ft.displayName);
        scanBar.setStyle("-fx-accent: " + ft.color + "; -fx-background-color: #1A1A2E; -fx-background-radius: 4; -fx-pref-height: 6px;");

        // Bounce animation on result card
        ScaleTransition bounce = new ScaleTransition(Duration.millis(200), resultCard);
        bounce.setFromX(0.96); bounce.setFromY(0.96);
        bounce.setToX(1.0);    bounce.setToY(1.0);
        bounce.play();

        // Animate drop zone
        dropLabel.setText("✔  " + file.getName());
        dropZone.setStyle(
                "-fx-background-color: #13131F; -fx-background-radius: 10; " +
                "-fx-border-color: " + ft.color + "; -fx-border-radius: 10; " +
                "-fx-border-width: 2; -fx-border-style: solid;"
        );
    }

    private void highlightTableRow(FileSignature.FileType ft) {
        if (tableRows == null) return;
        String[] types = {"PDF","PNG","JPEG","ZIP","MP4","GIF"};
        String[] colors={
                "#E74C3C",
                "#27AE60",
                "#F39C12",
                "#9B59B6",
                "#8E44AD",
                "#1ABC9C"
        };

        for (int i = 0; i < tableRows.length; i++) {
            boolean match = ft.name().startsWith(types[i]) ||
                    (types[i].equals("ZIP") && (ft == FileSignature.FileType.ZIP ||
                            ft == FileSignature.FileType.DOCX ||
                            ft == FileSignature.FileType.XLSX ||
                            ft == FileSignature.FileType.JAR));
            if (match) {
                tableRows[i].setStyle(
                        "-fx-background-color: " + colors[i] + "22; -fx-background-radius: 6; " +
                        "-fx-border-color: " + colors[i] + "; -fx-border-radius: 6; -fx-border-width: 1;"
                );
            } else {
                tableRows[i].setStyle(
                        "-fx-background-color: #13131F; -fx-background-radius: 6; " +
                        "-fx-border-color: #1E1E30; -fx-border-radius: 6; -fx-border-width: 1;"
                );
            }
        }
    }

    private void showError(String msg) {
        resultTypeLabel.setText("Error reading file");
        resultDescLabel.setText(msg);
        resultCard.setStyle("-fx-background-color: #13131F; -fx-background-radius: 10; -fx-border-color: #E74C3C; -fx-border-radius: 10; -fx-border-width: 2;");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private Button styledButton(String text, String bg, String hover) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + bg + "; -fx-text-fill: white; " +
                "-fx-font-family: 'Courier New'; -fx-font-size: 12px; " +
                "-fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;"
        );
        btn.setOnMouseEntered(e -> btn.setStyle(
                "-fx-background-color: " + hover + "; -fx-text-fill: white; " +
                "-fx-font-family: 'Courier New'; -fx-font-size: 12px; " +
                "-fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;"
        ));
        btn.setOnMouseExited(e -> btn.setStyle(
                "-fx-background-color: " + bg + "; -fx-text-fill: white; " +
                "-fx-font-family: 'Courier New'; -fx-font-size: 12px; " +
                "-fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;"
        ));
        return btn;
    }

    private Button tabButton(String text, boolean active) {
        Button btn = new Button(text);
        btn.setStyle(tabStyle(active));
        return btn;
    }

    private String tabStyle(boolean active) {
        return active
                ? "-fx-background-color: #0A0A10; -fx-text-fill: #7777CC; -fx-font-family: 'Courier New'; " +
                  "-fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 8 16; " +
                  "-fx-border-color: #1E1E30 #1E1E30 #0A0A10 #1E1E30; -fx-border-width: 1; -fx-background-radius: 6 6 0 0; -fx-cursor: hand;"
                : "-fx-background-color: #13131F; -fx-text-fill: #3A3A66; -fx-font-family: 'Courier New'; " +
                  "-fx-font-size: 10px; -fx-padding: 8 16; " +
                  "-fx-border-color: transparent; -fx-background-radius: 6 6 0 0; -fx-cursor: hand;";
    }

    private String dropZoneStyle(boolean dragOver) {
        return dragOver
                ? "-fx-background-color: #5E5EFF22; -fx-background-radius: 10; " +
                  "-fx-border-color: #5E5EFF; -fx-border-radius: 10; -fx-border-width: 2; -fx-border-style: dashed;"
                : "-fx-background-color: #13131F; -fx-background-radius: 10; " +
                  "-fx-border-color: #2A2A50; -fx-border-radius: 10; -fx-border-width: 2; -fx-border-style: dashed;";
    }

    private String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
