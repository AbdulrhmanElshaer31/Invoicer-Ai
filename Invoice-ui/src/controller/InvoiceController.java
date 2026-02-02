package controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.*;
import javafx.util.converter.DoubleStringConverter;
import javafx.util.converter.IntegerStringConverter;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

import java.awt.Desktop;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class InvoiceController implements Initializable {

    // ==================== Invoice Information ====================
    @FXML private TextField invoiceNumberField;
    @FXML private DatePicker invoiceDatePicker;
    @FXML private DatePicker dueDatePicker;
    @FXML private TextField paymentMethodField;
    @FXML private TextField currencyField;
    @FXML private TextField statusField;

    // ==================== Client Information ====================
    @FXML private TextField clientNameField;
    @FXML private TextField clientEmailField;
    @FXML private TextField clientPhoneField;
    @FXML private TextField companyNameField;
    @FXML private TextArea clientAddressArea;

    // ==================== Items Table ====================
    @FXML private TableView<InvoiceItem> itemsTable;
    @FXML private TableColumn<InvoiceItem, String> descriptionCol;
    @FXML private TableColumn<InvoiceItem, Integer> quantityCol;
    @FXML private TableColumn<InvoiceItem, Double> unitPriceCol;
    @FXML private TableColumn<InvoiceItem, Double> taxCol;
    @FXML private TableColumn<InvoiceItem, Double> totalCol;
    @FXML private TableColumn<InvoiceItem, Void> actionsCol;

    // ==================== Summary Labels ====================
    @FXML private Label subtotalLabel;
    @FXML private Label taxLabel;
    @FXML private Label totalLabel;

    // ==================== Notes ====================
    @FXML private TextArea notesArea;

    // ==================== Buttons ====================
    @FXML private Button addItemBtn;
    @FXML private Button previewBtn;
    @FXML private Button generatePdfBtn;
    @FXML private Button saveInvoiceBtn;
    @FXML private Button showGeneratedBtn;
    @FXML private Button closeInvoicesListBtn;

    // ==================== Counter & Invoices List ====================
    @FXML private Label generatedCountLabel;
    @FXML private VBox generatedInvoicesBox;
    @FXML private ListView<GeneratedInvoiceItem> generatedInvoicesList;

    // ==================== Data ====================
    private ObservableList<InvoiceItem> items = FXCollections.observableArrayList();
    private ObservableList<GeneratedInvoiceItem> generatedInvoices = FXCollections.observableArrayList();
    private int generatedCount = 0;

    private static final String API_BASE = "http://localhost:8080/api";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTableColumns();
        setupEditableTable();
        itemsTable.setItems(items);

        // Set default values
        currencyField.setText("EGP");
        statusField.setText("Unpaid");
        invoiceDatePicker.setValue(LocalDate.now());
        dueDatePicker.setValue(LocalDate.now().plusDays(30));

        // Generate default invoice number
        invoiceNumberField.setText("INV-" + System.currentTimeMillis() % 100000);

        // Add listener for currency changes
        currencyField.textProperty().addListener((obs, oldVal, newVal) -> updateSummary());

        // Setup generated invoices list
        if (generatedInvoicesList != null) {
            generatedInvoicesList.setItems(generatedInvoices);
            generatedInvoicesList.setCellFactory(lv -> new ListCell<GeneratedInvoiceItem>() {
                @Override
                protected void updateItem(GeneratedInvoiceItem item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        HBox hbox = new HBox(12);
                        hbox.setAlignment(Pos.CENTER_LEFT);
                        hbox.setPadding(new Insets(8, 12, 8, 12));
                        hbox.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 8;");
                        
                        Label nameLabel = new Label(item.getName());
                        nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
                        
                        Label dateLabel = new Label(item.getDate());
                        dateLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12;");
                        
                        Label amountLabel = new Label(item.getAmount());
                        amountLabel.setStyle("-fx-text-fill: #2563EB; -fx-font-weight: bold;");
                        
                        Button viewBtn = new Button("View");
                        viewBtn.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #2563EB; -fx-background-radius: 6; -fx-cursor: hand;");
                        viewBtn.setOnAction(e -> openInvoicePreview(item));
                        
                        hbox.getChildren().addAll(nameLabel, dateLabel, amountLabel, viewBtn);
                        HBox.setHgrow(nameLabel, javafx.scene.layout.Priority.ALWAYS);
                        setGraphic(hbox);
                    }
                }
            });
        }

        // Load generated invoices count
        loadGeneratedInvoicesCount();
    }

    private void setupTableColumns() {
        // Description Column
        descriptionCol.setCellValueFactory(data -> data.getValue().descriptionProperty());
        descriptionCol.setCellFactory(TextFieldTableCell.forTableColumn());
        descriptionCol.setOnEditCommit(event -> {
            event.getRowValue().setDescription(event.getNewValue());
        });

        // Quantity Column
        quantityCol.setCellValueFactory(data -> data.getValue().quantityProperty().asObject());
        quantityCol.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        quantityCol.setOnEditCommit(event -> {
            event.getRowValue().setQuantity(event.getNewValue());
            updateSummary();
        });

        // Unit Price Column
        unitPriceCol.setCellValueFactory(data -> data.getValue().unitPriceProperty().asObject());
        unitPriceCol.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        unitPriceCol.setOnEditCommit(event -> {
            event.getRowValue().setUnitPrice(event.getNewValue());
            updateSummary();
        });

        // Tax Column
        taxCol.setCellValueFactory(data -> data.getValue().taxPercentProperty().asObject());
        taxCol.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        taxCol.setOnEditCommit(event -> {
            event.getRowValue().setTaxPercent(event.getNewValue());
            updateSummary();
        });

        // Total Column (calculated, non-editable)
        totalCol.setCellValueFactory(data -> {
            InvoiceItem item = data.getValue();
            double total = item.getQuantity() * item.getUnitPrice() * (1 + item.getTaxPercent() / 100);
            return new SimpleDoubleProperty(total).asObject();
        });
        totalCol.setCellFactory(col -> new TableCell<InvoiceItem, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        // Actions Column (Delete Button)
        actionsCol.setCellFactory(col -> new TableCell<InvoiceItem, Void>() {
            private final Button deleteBtn = new Button("🗑 Delete");

            {
                deleteBtn.getStyleClass().add("delete-btn");
                deleteBtn.setOnAction(event -> {
                    InvoiceItem item = getTableView().getItems().get(getIndex());
                    items.remove(item);
                    updateSummary();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(deleteBtn);
                }
            }
        });
    }

    private void setupEditableTable() {
        itemsTable.setEditable(true);
    }

    // ==================== Event Handlers ====================

    @FXML
    private void handleAddItem() {
        InvoiceItem newItem = new InvoiceItem("New Item", 1, 0.0, 0.0);
        items.add(newItem);
        updateSummary();

        // Select the new row for editing
        itemsTable.getSelectionModel().select(newItem);
        itemsTable.scrollTo(newItem);
    }

    @FXML
    private void handleShowGeneratedInvoices() {
        if (generatedInvoicesBox != null) {
            boolean isVisible = generatedInvoicesBox.isVisible();
            generatedInvoicesBox.setVisible(!isVisible);
            generatedInvoicesBox.setManaged(!isVisible);
            
            if (!isVisible) {
                loadGeneratedInvoices();
            }
        }
    }

    @FXML
    private void handleCloseInvoicesList() {
        if (generatedInvoicesBox != null) {
            generatedInvoicesBox.setVisible(false);
            generatedInvoicesBox.setManaged(false);
        }
    }

    private void loadGeneratedInvoicesCount() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/invoices/generated");
                if (response != null) {
                    int count = countArrayItems(response);
                    Platform.runLater(() -> {
                        generatedCount = count;
                        if (generatedCountLabel != null) {
                            generatedCountLabel.setText(String.valueOf(count));
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadGeneratedInvoices() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/invoices/generated");
                if (response != null) {
                    List<GeneratedInvoiceItem> invoices = parseGeneratedInvoices(response);
                    Platform.runLater(() -> {
                        generatedInvoices.setAll(invoices);
                        generatedCount = invoices.size();
                        if (generatedCountLabel != null) {
                            generatedCountLabel.setText(String.valueOf(generatedCount));
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private List<GeneratedInvoiceItem> parseGeneratedInvoices(String json) {
        List<GeneratedInvoiceItem> list = new ArrayList<>();
        if (json == null || json.isEmpty()) return list;

        int depth = 0, objStart = -1;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                if (depth == 0) objStart = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && objStart != -1) {
                    String obj = json.substring(objStart, i + 1);
                    GeneratedInvoiceItem item = parseSingleGeneratedInvoice(obj);
                    if (item != null) list.add(item);
                    objStart = -1;
                }
            }
        }
        return list;
    }

    private GeneratedInvoiceItem parseSingleGeneratedInvoice(String json) {
        try {
            int id = extractIntValue(json, "id");
            String name = extractStringValue(json, "name");
            if (name.isEmpty()) name = extractStringValue(json, "customerName");
            
            String date = extractStringValue(json, "createdAt");
            if (date.length() > 10) date = date.substring(0, 10);
            
            double amount = extractDoubleValue(json, "totalAmount");
            String currency = extractStringValue(json, "currency");
            if (currency.isEmpty()) currency = "EGP";
            
            String filePath = extractStringValue(json, "filePath");
            
            return new GeneratedInvoiceItem(id, name, date, String.format("%.2f %s", amount, currency), filePath);
        } catch (Exception e) {
            return null;
        }
    }

    private void openInvoicePreview(GeneratedInvoiceItem invoice) {
        if (invoice.getFilePath() == null || invoice.getFilePath().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No File", "This invoice does not have a file attached.");
            return;
        }

        // Try to download and open the PDF
        new Thread(() -> {
            try {
                String downloadUrl = API_BASE + "/invoices/" + invoice.getId() + "/download";
                URL url = new URL(downloadUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                
                String token = SessionManager.getInstance().getToken();
                if (token != null && !token.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                if (conn.getResponseCode() == 200) {
                    // Save to temp file and open
                    File tempFile = File.createTempFile("invoice_" + invoice.getId(), ".pdf");
                    tempFile.deleteOnExit();
                    
                    try (InputStream in = conn.getInputStream();
                         FileOutputStream out = new FileOutputStream(tempFile)) {
                        byte[] buffer = new byte[8192];
                        int bytesRead;
                        while ((bytesRead = in.read(buffer)) != -1) {
                            out.write(buffer, 0, bytesRead);
                        }
                    }

                    // Open with default PDF viewer
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(tempFile);
                    } else {
                        Platform.runLater(() -> showAlert(Alert.AlertType.INFORMATION, "File Downloaded", 
                            "PDF saved to: " + tempFile.getAbsolutePath()));
                    }
                } else {
                    Platform.runLater(() -> {
                        try {
                            showAlert(Alert.AlertType.ERROR, "Error",
                                "Failed to download invoice. Error code: " + conn.getResponseCode());
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", 
                    "Error opening invoice: " + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void handleGeneratePDF() {
        if (!validateForm()) {
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Invoice PDF");
        fileChooser.setInitialFileName("Invoice_" + invoiceNumberField.getText() + ".pdf");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf")
        );

        Stage stage = (Stage) generatePdfBtn.getScene().getWindow();
        File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            generatePDF(file);
        }
    }

    private void generatePDF(File file) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream content = new PDPageContentStream(document, page);

            PDType1Font fontRegular = PDType1Font.HELVETICA;
            PDType1Font fontBold = PDType1Font.HELVETICA_BOLD;

            float pageWidth = page.getMediaBox().getWidth();
            float margin = 50;
            float y = 780;
            String currency = getCurrency();

            // ============ HEADER ============
            content.beginText();
            content.setFont(fontBold, 28);
            content.newLineAtOffset(margin, y);
            content.showText("INVOICE");
            content.endText();

            // Status Badge
            content.beginText();
            content.setFont(fontBold, 12);
            content.newLineAtOffset(pageWidth - margin - 80, y);
            content.showText(statusField.getText().toUpperCase());
            content.endText();

            y -= 50;

            // ============ INVOICE INFO ============
            content.beginText();
            content.setFont(fontRegular, 11);
            content.newLineAtOffset(margin, y);
            content.showText("Invoice Number: " + invoiceNumberField.getText());
            content.endText();

            content.beginText();
            content.setFont(fontRegular, 11);
            content.newLineAtOffset(pageWidth - margin - 150, y);
            content.showText("Date: " + formatDate(invoiceDatePicker.getValue()));
            content.endText();

            y -= 18;

            content.beginText();
            content.setFont(fontRegular, 11);
            content.newLineAtOffset(margin, y);
            content.showText("Payment Method: " + paymentMethodField.getText());
            content.endText();

            content.beginText();
            content.setFont(fontRegular, 11);
            content.newLineAtOffset(pageWidth - margin - 150, y);
            content.showText("Due Date: " + formatDate(dueDatePicker.getValue()));
            content.endText();

            y -= 40;

            // ============ BILL TO ============
            content.beginText();
            content.setFont(fontBold, 14);
            content.newLineAtOffset(margin, y);
            content.showText("Bill To:");
            content.endText();

            y -= 20;

            content.beginText();
            content.setFont(fontBold, 12);
            content.newLineAtOffset(margin, y);
            content.showText(clientNameField.getText());
            content.endText();

            y -= 16;

            if (!companyNameField.getText().isEmpty()) {
                content.beginText();
                content.setFont(fontRegular, 11);
                content.newLineAtOffset(margin, y);
                content.showText(companyNameField.getText());
                content.endText();
                y -= 16;
            }

            if (!clientEmailField.getText().isEmpty()) {
                content.beginText();
                content.setFont(fontRegular, 11);
                content.newLineAtOffset(margin, y);
                content.showText("Email: " + clientEmailField.getText());
                content.endText();
                y -= 16;
            }

            if (!clientPhoneField.getText().isEmpty()) {
                content.beginText();
                content.setFont(fontRegular, 11);
                content.newLineAtOffset(margin, y);
                content.showText("Phone: " + clientPhoneField.getText());
                content.endText();
                y -= 16;
            }

            if (!clientAddressArea.getText().isEmpty()) {
                content.beginText();
                content.setFont(fontRegular, 11);
                content.newLineAtOffset(margin, y);
                content.showText("Address: " + clientAddressArea.getText().replace("\n", ", "));
                content.endText();
                y -= 16;
            }

            y -= 30;

            // ============ TABLE HEADER ============
            float[] colWidths = {200, 60, 80, 60, 90};
            float tableX = margin;

            // Header background
            content.setNonStrokingColor(0.9f, 0.9f, 0.9f);
            content.addRect(tableX, y - 5, pageWidth - 2 * margin, 22);
            content.fill();
            content.setNonStrokingColor(0, 0, 0);

            content.beginText();
            content.setFont(fontBold, 11);
            content.newLineAtOffset(tableX + 5, y);
            content.showText("Description");
            content.endText();

            content.beginText();
            content.newLineAtOffset(tableX + colWidths[0] + 5, y);
            content.showText("Qty");
            content.endText();

            content.beginText();
            content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + 5, y);
            content.showText("Unit Price");
            content.endText();

            content.beginText();
            content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + colWidths[2] + 5, y);
            content.showText("Tax %");
            content.endText();

            content.beginText();
            content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + colWidths[2] + colWidths[3] + 5, y);
            content.showText("Total");
            content.endText();

            y -= 25;

            // ============ TABLE ROWS ============
            content.setFont(fontRegular, 10);
            for (InvoiceItem item : items) {
                double itemTotal = item.getQuantity() * item.getUnitPrice() * (1 + item.getTaxPercent() / 100);

                content.beginText();
                content.newLineAtOffset(tableX + 5, y);
                content.showText(truncateText(item.getDescription(), 35));
                content.endText();

                content.beginText();
                content.newLineAtOffset(tableX + colWidths[0] + 5, y);
                content.showText(String.valueOf(item.getQuantity()));
                content.endText();

                content.beginText();
                content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + 5, y);
                content.showText(String.format("%.2f", item.getUnitPrice()));
                content.endText();

                content.beginText();
                content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + colWidths[2] + 5, y);
                content.showText(String.format("%.1f%%", item.getTaxPercent()));
                content.endText();

                content.beginText();
                content.newLineAtOffset(tableX + colWidths[0] + colWidths[1] + colWidths[2] + colWidths[3] + 5, y);
                content.showText(String.format("%.2f %s", itemTotal, currency));
                content.endText();

                y -= 20;
            }

            // ============ LINE ============
            y -= 10;
            content.moveTo(pageWidth - margin - 200, y);
            content.lineTo(pageWidth - margin, y);
            content.stroke();
            y -= 20;

            // ============ SUMMARY ============
            double subtotal = calculateSubtotal();
            double tax = calculateTax();
            double total = subtotal + tax;

            content.beginText();
            content.setFont(fontRegular, 11);
            content.newLineAtOffset(pageWidth - margin - 180, y);
            content.showText("Subtotal:");
            content.endText();
            content.beginText();
            content.newLineAtOffset(pageWidth - margin - 80, y);
            content.showText(String.format("%.2f %s", subtotal, currency));
            content.endText();

            y -= 18;

            content.beginText();
            content.newLineAtOffset(pageWidth - margin - 180, y);
            content.showText("Tax:");
            content.endText();
            content.beginText();
            content.newLineAtOffset(pageWidth - margin - 80, y);
            content.showText(String.format("%.2f %s", tax, currency));
            content.endText();

            y -= 25;

            content.beginText();
            content.setFont(fontBold, 14);
            content.newLineAtOffset(pageWidth - margin - 180, y);
            content.showText("TOTAL:");
            content.endText();
            content.beginText();
            content.newLineAtOffset(pageWidth - margin - 80, y);
            content.showText(String.format("%.2f %s", total, currency));
            content.endText();

            // ============ NOTES ============
            if (!notesArea.getText().isEmpty()) {
                y -= 50;
                content.beginText();
                content.setFont(fontBold, 12);
                content.newLineAtOffset(margin, y);
                content.showText("Notes:");
                content.endText();

                y -= 18;
                content.beginText();
                content.setFont(fontRegular, 10);
                content.newLineAtOffset(margin, y);
                String notes = notesArea.getText().replace("\n", " ");
                content.showText(truncateText(notes, 80));
                content.endText();
            }

            // ============ FOOTER ============
            content.beginText();
            content.setFont(fontRegular, 9);
            content.newLineAtOffset(margin, 40);
            content.showText("Thank you for your business!");
            content.endText();

            content.close();
            document.save(file);

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Invoice PDF generated successfully!\nSaved to: " + file.getAbsolutePath());

        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Error",
                    "Failed to generate PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handlePreview() {
        StringBuilder preview = new StringBuilder();
        preview.append("═══════════════════════════════════════\n");
        preview.append("              INVOICE PREVIEW\n");
        preview.append("═══════════════════════════════════════\n\n");

        preview.append("Invoice #: ").append(invoiceNumberField.getText()).append("\n");
        preview.append("Date: ").append(formatDate(invoiceDatePicker.getValue())).append("\n");
        preview.append("Due Date: ").append(formatDate(dueDatePicker.getValue())).append("\n");
        preview.append("Status: ").append(statusField.getText()).append("\n\n");

        preview.append("───────────────────────────────────────\n");
        preview.append("CLIENT INFORMATION\n");
        preview.append("───────────────────────────────────────\n");
        preview.append("Name: ").append(clientNameField.getText()).append("\n");
        if (!companyNameField.getText().isEmpty()) {
            preview.append("Company: ").append(companyNameField.getText()).append("\n");
        }
        if (!clientEmailField.getText().isEmpty()) {
            preview.append("Email: ").append(clientEmailField.getText()).append("\n");
        }
        if (!clientPhoneField.getText().isEmpty()) {
            preview.append("Phone: ").append(clientPhoneField.getText()).append("\n");
        }

        preview.append("\n───────────────────────────────────────\n");
        preview.append("ITEMS\n");
        preview.append("───────────────────────────────────────\n");

        String currency = getCurrency();
        for (InvoiceItem item : items) {
            double itemTotal = item.getQuantity() * item.getUnitPrice() * (1 + item.getTaxPercent() / 100);
            preview.append(String.format("• %s\n  Qty: %d × %.2f (Tax: %.1f%%) = %.2f %s\n\n",
                    item.getDescription(), item.getQuantity(), item.getUnitPrice(),
                    item.getTaxPercent(), itemTotal, currency));
        }

        preview.append("───────────────────────────────────────\n");
        preview.append(String.format("Subtotal: %.2f %s\n", calculateSubtotal(), currency));
        preview.append(String.format("Tax: %.2f %s\n", calculateTax(), currency));
        preview.append(String.format("TOTAL: %.2f %s\n", calculateSubtotal() + calculateTax(), currency));
        preview.append("═══════════════════════════════════════\n");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Invoice Preview");
        alert.setHeaderText("Preview of Invoice " + invoiceNumberField.getText());

        TextArea textArea = new TextArea(preview.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);
        textArea.setStyle("-fx-font-family: 'Courier New', monospace; -fx-font-size: 12px;");

        alert.getDialogPane().setContent(textArea);
        alert.getDialogPane().setPrefSize(500, 450);
        alert.showAndWait();
    }

    @FXML
    private void handleSaveInvoice() {
        if (!validateForm()) {
            return;
        }

        // The backend expects JSON body, not multipart form data for generated invoices
        new Thread(() -> {
            try {
                URL url = new URL(API_BASE + "/invoices/generated");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Accept", "application/json");

                String token = SessionManager.getInstance().getToken();
                if (token != null && !token.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                int expenseTypeId = fetchFirstExpenseTypeId();
                if (expenseTypeId <= 0) {
                    Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error",
                            "You must create at least one Expense Type before saving a generated invoice."));
                    return;
                }

                // Build items JSON
                StringBuilder itemsJson = new StringBuilder("[");
                for (int i = 0; i < items.size(); i++) {
                    InvoiceItem item = items.get(i);
                    if (i > 0) itemsJson.append(",");
                    itemsJson.append("{")
                            .append("\"description\":\"").append(escapeJson(item.getDescription())).append("\",")
                            .append("\"quantity\":").append(item.getQuantity()).append(",")
                            .append("\"unitPrice\":").append(item.getUnitPrice()).append(",")
                            .append("\"taxPercent\":").append(item.getTaxPercent())
                            .append("}");
                }
                itemsJson.append("]");

                // Build JSON payload matching GeneratedInvoiceRequest DTO
                // IMPORTANT: itemsJson must be a STRING, not a JSON array directly
                StringBuilder jsonPayload = new StringBuilder("{");
                jsonPayload.append("\"name\":\"").append(escapeJson(invoiceNumberField.getText())).append("\",");
                jsonPayload.append("\"invoiceNumber\":\"").append(escapeJson(invoiceNumberField.getText())).append("\",");
                jsonPayload.append("\"amount\":").append(calculateSubtotal() + calculateTax()).append(",");
                jsonPayload.append("\"tax\":").append(calculateTax()).append(",");
                jsonPayload.append("\"discount\":0,");
                
                // Payment status - must match enum (PAID, UNPAID, PENDING)
                String paymentStatus = statusField.getText().toUpperCase().trim();
                if (!paymentStatus.equals("PAID") && !paymentStatus.equals("PENDING")) {
                    paymentStatus = "UNPAID";
                }
                jsonPayload.append("\"paymentStatus\":\"").append(paymentStatus).append("\",");
                
                // Transaction type - must match enum (DEBIT, CREDIT)
                jsonPayload.append("\"transactionType\":\"DEBIT\",");

                // TEMP compatibility: send a real expenseTypeId owned by the user
                jsonPayload.append("\"expenseTypeId\":").append(expenseTypeId).append(",");
                
                jsonPayload.append("\"isDraft\":false,");
                jsonPayload.append("\"customerName\":\"").append(escapeJson(clientNameField.getText())).append("\",");
                jsonPayload.append("\"customerAddress\":\"").append(escapeJson(clientAddressArea.getText())).append("\",");
                
                // itemsJson must be a STRING containing the JSON array, not the array itself
                jsonPayload.append("\"itemsJson\":\"").append(escapeJson(itemsJson.toString())).append("\",");
                
                if (invoiceDatePicker.getValue() != null) {
                    jsonPayload.append("\"invoiceDate\":\"").append(invoiceDatePicker.getValue().toString()).append("\",");
                }
                if (dueDatePicker.getValue() != null) {
                    jsonPayload.append("\"dueDate\":\"").append(dueDatePicker.getValue().toString()).append("\",");
                }
                
                jsonPayload.append("\"description\":\"").append(escapeJson(notesArea.getText())).append("\"");
                jsonPayload.append("}");

                System.out.println("Sending Invoice JSON: " + jsonPayload.toString());

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonPayload.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                
                if (responseCode >= 200 && responseCode < 300) {
                    Platform.runLater(() -> {
                        showAlert(Alert.AlertType.INFORMATION, "Success", 
                            "Invoice saved successfully!");
                        
                        // Update counter
                        generatedCount++;
                        if (generatedCountLabel != null) {
                            generatedCountLabel.setText(String.valueOf(generatedCount));
                        }
                        
                        // Clear form for next invoice
                        clearForm();
                    });
                } else {
                    // Read error response
                    BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) errorResponse.append(line);
                    errorReader.close();
                    
                    System.err.println("API Error (" + responseCode + "): " + errorResponse.toString());
                    
                    Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to save invoice. Error code: " + responseCode + "\n" + errorResponse.toString()));
                }

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", 
                    "Error saving invoice: " + e.getMessage()));
            }
        }).start();
    }
    
    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    private void addFormField(PrintWriter writer, String boundary, String name, String value) {
        writer.append("--").append(boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"").append(name).append("\"\r\n");
        writer.append("\r\n");
        writer.append(value != null ? value : "").append("\r\n");
    }

    private void clearForm() {
        // Generate new invoice number
        invoiceNumberField.setText("INV-" + System.currentTimeMillis() % 100000);
        invoiceDatePicker.setValue(LocalDate.now());
        dueDatePicker.setValue(LocalDate.now().plusDays(30));
        paymentMethodField.clear();
        statusField.setText("Unpaid");
        
        clientNameField.clear();
        clientEmailField.clear();
        clientPhoneField.clear();
        companyNameField.clear();
        clientAddressArea.clear();
        
        items.clear();
        notesArea.clear();
        
        updateSummary();
    }

    // ==================== Helper Methods ====================

    private void updateSummary() {
        String currency = getCurrency();
        double subtotal = calculateSubtotal();
        double tax = calculateTax();
        double total = subtotal + tax;

        subtotalLabel.setText(String.format("%.2f %s", subtotal, currency));
        taxLabel.setText(String.format("%.2f %s", tax, currency));
        totalLabel.setText(String.format("%.2f %s", total, currency));

        // Refresh table to update total column
        itemsTable.refresh();
    }

    private double calculateSubtotal() {
        return items.stream()
                .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())
                .sum();
    }

    private double calculateTax() {
        return items.stream()
                .mapToDouble(item -> item.getQuantity() * item.getUnitPrice() * (item.getTaxPercent() / 100))
                .sum();
    }

    private String getCurrency() {
        String currency = currencyField.getText();
        return (currency == null || currency.isEmpty()) ? "EGP" : currency.toUpperCase();
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (invoiceNumberField.getText().trim().isEmpty()) {
            errors.append("• Invoice number is required\n");
        }
        if (invoiceDatePicker.getValue() == null) {
            errors.append("• Invoice date is required\n");
        }
        if (dueDatePicker.getValue() == null) {
            errors.append("• Due date is required\n");
        }
        if (clientNameField.getText().trim().isEmpty()) {
            errors.append("• Client name is required\n");
        }
        if (items.isEmpty()) {
            errors.append("• At least one item is required\n");
        }

        if (errors.length() > 0) {
            showAlert(Alert.AlertType.WARNING, "Validation Error",
                    "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }
        return true;
    }

    private String formatDate(LocalDate date) {
        if (date == null) return "";
        return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private int countArrayItems(String json) {
        if (json == null || json.isEmpty()) return 0;
        int count = 0, depth = 0;
        for (char c : json.toCharArray()) {
            if (c == '{') { if (depth == 0) count++; depth++; }
            else if (c == '}') depth--;
        }
        return count;
    }

    private String extractStringValue(String json, String key) {
        String pattern = "\"" + key + "\":\"";
        int start = json.indexOf(pattern);
        if (start == -1) return "";
        start += pattern.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : "";
    }

    private int extractIntValue(String json, String key) {
        try {
            String pattern = "\"" + key + "\":";
            int start = json.indexOf(pattern);
            if (start == -1) return 0;
            start += pattern.length();
            while (start < json.length() && !Character.isDigit(json.charAt(start))) start++;
            int end = start;
            while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
            return Integer.parseInt(json.substring(start, end));
        } catch (Exception e) {
            return 0;
        }
    }

    private int fetchFirstExpenseTypeId() {
        try {
            String json = makeAuthenticatedGetRequest(API_BASE + "/expense-types");
            if (json == null || json.isEmpty() || json.equals("[]")) return 0;

            // pick first object's id
            int firstObjStart = json.indexOf('{');
            int firstObjEnd = json.indexOf('}', firstObjStart);
            if (firstObjStart == -1 || firstObjEnd == -1) return 0;

            String firstObj = json.substring(firstObjStart, firstObjEnd + 1);
            return extractIntValue(firstObj, "id");
        } catch (Exception e) {
            return 0;
        }
    }

    private double extractDoubleValue(String json, String key) {
        try {
            String pattern = "\"" + key + "\":";
            int start = json.indexOf(pattern);
            if (start == -1) return 0.0;
            start += pattern.length();
            while (start < json.length() && !Character.isDigit(json.charAt(start)) && json.charAt(start) != '-') start++;
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-')) end++;
            return Double.parseDouble(json.substring(start, end));
        } catch (Exception e) {
            return 0.0;
        }
    }

    private String makeAuthenticatedGetRequest(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Content-Type", "application/json");

        String token = SessionManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        if (conn.getResponseCode() == 200) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                return extractDataFromResponse(response.toString());
            }
        }
        return null;
    }

    private String extractDataFromResponse(String response) {
        int dataStart = response.indexOf("\"data\":");
        if (dataStart == -1) return response;
        dataStart += 7;
        int depth = 0, dataEnd = dataStart;
        boolean inString = false;
        for (int i = dataStart; i < response.length(); i++) {
            char c = response.charAt(i);
            if (c == '"' && (i == 0 || response.charAt(i-1) != '\\')) inString = !inString;
            if (!inString) {
                if (c == '[' || c == '{') depth++;
                else if (c == ']' || c == '}') depth--;
                if (depth == 0 && (c == ']' || c == '}')) { dataEnd = i + 1; break; }
            }
        }
        return response.substring(dataStart, dataEnd);
    }

    // ==================== Inner Class: InvoiceItem ====================

    public static class InvoiceItem {
        private final StringProperty description = new SimpleStringProperty();
        private final IntegerProperty quantity = new SimpleIntegerProperty();
        private final DoubleProperty unitPrice = new SimpleDoubleProperty();
        private final DoubleProperty taxPercent = new SimpleDoubleProperty();

        public InvoiceItem(String description, int quantity, double unitPrice, double taxPercent) {
            this.description.set(description);
            this.quantity.set(quantity);
            this.unitPrice.set(unitPrice);
            this.taxPercent.set(taxPercent);
        }

        // Description
        public String getDescription() { return description.get(); }
        public void setDescription(String value) { description.set(value); }
        public StringProperty descriptionProperty() { return description; }

        // Quantity
        public int getQuantity() { return quantity.get(); }
        public void setQuantity(int value) { quantity.set(value); }
        public IntegerProperty quantityProperty() { return quantity; }

        // Unit Price
        public double getUnitPrice() { return unitPrice.get(); }
        public void setUnitPrice(double value) { unitPrice.set(value); }
        public DoubleProperty unitPriceProperty() { return unitPrice; }

        // Tax Percent
        public double getTaxPercent() { return taxPercent.get(); }
        public void setTaxPercent(double value) { taxPercent.set(value); }
        public DoubleProperty taxPercentProperty() { return taxPercent; }

        // Total (calculated)
        public double getTotal() {
            return quantity.get() * unitPrice.get() * (1 + taxPercent.get() / 100);
        }
    }

    // ==================== Inner Class: GeneratedInvoiceItem ====================

    public static class GeneratedInvoiceItem {
        private int id;
        private String name;
        private String date;
        private String amount;
        private String filePath;

        public GeneratedInvoiceItem(int id, String name, String date, String amount, String filePath) {
            this.id = id;
            this.name = name;
            this.date = date;
            this.amount = amount;
            this.filePath = filePath;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getDate() { return date; }
        public String getAmount() { return amount; }
        public String getFilePath() { return filePath; }
    }
}
