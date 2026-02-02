package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ManagementController - Handles CRUD operations for Invoices, Cost Centers, and Expense Types
 * All API calls are authenticated using JWT tokens from SessionManager
 */
public class ManagementController implements Initializable {

    // ============== INVOICES TABLE ==============
    @FXML private TableView<InvoiceData> invoicesTable;
    @FXML private TableColumn<InvoiceData, String> invoiceNameCol;
    @FXML private TableColumn<InvoiceData, String> costCenterCol;
    @FXML private TableColumn<InvoiceData, String> expenseTypeCol;
    @FXML private TableColumn<InvoiceData, String> dateModifiedCol;
    @FXML private TableColumn<InvoiceData, String> statusCol;
    @FXML private TableColumn<InvoiceData, String> invoiceActionsCol;
    @FXML private TextField invoiceSearchField;
    @FXML private Button invoiceSearchBtn;
    @FXML private Button uploadInvoiceBtn;

    // ============== INVOICE FILTERS ==============
    @FXML private ComboBox<String> paymentStatusFilter;
    @FXML private javafx.scene.control.DatePicker fromDateFilter;
    @FXML private javafx.scene.control.DatePicker toDateFilter;
    @FXML private Button applyFilterBtn;
    @FXML private Button clearFilterBtn;

    // ============== COST CENTERS TABLE ==============
    @FXML private TableView<CostCenterData> costCentersTable;
    @FXML private TableColumn<CostCenterData, String> costCenterNameCol;
    @FXML private TableColumn<CostCenterData, String> descriptionCol;
    @FXML private TableColumn<CostCenterData, String> dateCreatedCol;
    @FXML private TableColumn<CostCenterData, String> costCenterActionsCol;
    @FXML private TextField costCenterSearchField;
    @FXML private Button costCenterSearchBtn;
    @FXML private Button addCostCenterBtn;

    // ============== EXPENSE TYPES TABLE ==============
    @FXML private TableView<ExpenseTypeData> expenseTypesTable;
    @FXML private TableColumn<ExpenseTypeData, String> expenseTypeNameCol;
    @FXML private TableColumn<ExpenseTypeData, String> costCenterRefCol;
    @FXML private TableColumn<ExpenseTypeData, String> expenseDateModifiedCol;
    @FXML private TableColumn<ExpenseTypeData, String> expenseTypeActionsCol;
    @FXML private TextField expenseTypeSearchField;
    @FXML private Button expenseTypeSearchBtn;
    @FXML private Button addExpenseTypeBtn;

    // ============== DATA LISTS ==============
    private ObservableList<InvoiceData> invoicesList = FXCollections.observableArrayList();
    private ObservableList<CostCenterData> costCentersList = FXCollections.observableArrayList();
    private ObservableList<ExpenseTypeData> expenseTypesList = FXCollections.observableArrayList();

    private List<InvoiceData> allInvoices = new ArrayList<>();
    private List<CostCenterData> allCostCenters = new ArrayList<>();
    private List<ExpenseTypeData> allExpenseTypes = new ArrayList<>();

    // ============== API CONFIG ==============
    private static final String API_BASE = "http://localhost:8080/api";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupInvoicesTable();
        setupCostCentersTable();
        setupExpenseTypesTable();
        setupSearchListeners();
        setupFilters();
        loadAllData();
    }

    /**
     * Refresh all data on the Management page
     */
    @FXML
    private void handleRefreshManagement() {
        loadAllData();
    }

    // ============== SETUP FILTERS ==============
    private void setupFilters() {
        // Initialize payment status filter options
        if (paymentStatusFilter != null) {
            paymentStatusFilter.getItems().addAll("All", "PAID", "UNPAID");
            paymentStatusFilter.setValue("All");
        }
    }

    // ============== APPLY FILTERS ==============
    @FXML
    private void applyFilters() {
        String statusFilter = paymentStatusFilter != null ? paymentStatusFilter.getValue() : "All";
        java.time.LocalDate fromDate = fromDateFilter != null ? fromDateFilter.getValue() : null;
        java.time.LocalDate toDate = toDateFilter != null ? toDateFilter.getValue() : null;

        List<InvoiceData> filtered = allInvoices.stream()
                .filter(invoice -> {
                    // Filter by payment status
                    if (statusFilter != null && !statusFilter.equals("All")) {
                        if (!invoice.getStatus().equalsIgnoreCase(statusFilter)) {
                            return false;
                        }
                    }

                    // Filter by date range
                    if (fromDate != null || toDate != null) {
                        try {
                            String dateStr = invoice.getDateModified();
                            if (dateStr != null && !dateStr.isEmpty()) {
                                // Parse date from various formats
                                java.time.LocalDate invoiceDate = parseInvoiceDate(dateStr);
                                if (invoiceDate != null) {
                                    if (fromDate != null && invoiceDate.isBefore(fromDate)) {
                                        return false;
                                    }
                                    if (toDate != null && invoiceDate.isAfter(toDate)) {
                                        return false;
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // If date parsing fails, include the invoice
                        }
                    }

                    return true;
                })
                .collect(Collectors.toList());

        invoicesList.setAll(filtered);

        // Show filter result message
        if (filtered.isEmpty()) {
            showInfo("No invoices match the selected filters.");
        }
    }

    private java.time.LocalDate parseInvoiceDate(String dateStr) {
        try {
            // Try ISO format first (2024-01-15T10:30:00)
            if (dateStr.contains("T")) {
                return java.time.LocalDate.parse(dateStr.substring(0, 10));
            }
            // Try simple date format (2024-01-15)
            if (dateStr.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
                return java.time.LocalDate.parse(dateStr.substring(0, 10));
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }
        return null;
    }

    @FXML
    private void clearFilters() {
        if (paymentStatusFilter != null) paymentStatusFilter.setValue("All");
        if (fromDateFilter != null) fromDateFilter.setValue(null);
        if (toDateFilter != null) toDateFilter.setValue(null);
        invoicesList.setAll(allInvoices);
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ============== INVOICES TABLE SETUP ==============
    private void setupInvoicesTable() {
        invoiceNameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCustomerName()));
        costCenterCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCostCenterName()));
        expenseTypeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getExpenseTypeName()));
        dateModifiedCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDateModified()));
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));

        // Status badge styling
        statusCol.setCellFactory(column -> new TableCell<InvoiceData, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle(null);
                } else {
                    setText(item);
                    if (item.equalsIgnoreCase("PAID")) {
                        setStyle("-fx-background-color: #D1FAE5; -fx-text-fill: #065F46; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-weight: bold;");
                    } else if (item.equalsIgnoreCase("UNPAID") || item.equalsIgnoreCase("PENDING")) {
                        setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-background-radius: 6; -fx-padding: 6 12; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Action buttons for invoices
        invoiceActionsCol.setCellFactory(column -> new TableCell<InvoiceData, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    HBox actionBox = createInvoiceActionButtons(getTableRow().getItem());
                    setGraphic(actionBox);
                }
            }
        });

        invoicesTable.setItems(invoicesList);
    }

    // ============== COST CENTERS TABLE SETUP ==============
    private void setupCostCentersTable() {
        costCenterNameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        descriptionCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDescription()));
        dateCreatedCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDateCreated()));

        costCenterActionsCol.setCellFactory(column -> new TableCell<CostCenterData, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    HBox actionBox = createCostCenterActionButtons(getTableRow().getItem());
                    setGraphic(actionBox);
                }
            }
        });

        costCentersTable.setItems(costCentersList);
    }

    // ============== EXPENSE TYPES TABLE SETUP ==============
    private void setupExpenseTypesTable() {
        expenseTypeNameCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        costCenterRefCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCostCenterName()));
        expenseDateModifiedCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDateModified()));

        expenseTypeActionsCol.setCellFactory(column -> new TableCell<ExpenseTypeData, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    HBox actionBox = createExpenseTypeActionButtons(getTableRow().getItem());
                    setGraphic(actionBox);
                }
            }
        });

        expenseTypesTable.setItems(expenseTypesList);
    }

    // ============== ACTION BUTTONS (3-dot menu) ==============
    private HBox createInvoiceActionButtons(InvoiceData invoice) {
        HBox actionBox = new HBox();
        actionBox.setStyle("-fx-alignment: CENTER;");

        MenuButton menuBtn = createActionMenuButton();
        
        MenuItem previewItem = new MenuItem("Preview");
        previewItem.setOnAction(e -> previewInvoice(invoice));
        
        MenuItem deleteItem = new MenuItem("Delete");
        deleteItem.setStyle("-fx-text-fill: #DC2626;");
        deleteItem.setOnAction(e -> confirmAndDeleteInvoice(invoice));

        menuBtn.getItems().addAll(previewItem, deleteItem);
        actionBox.getChildren().add(menuBtn);
        return actionBox;
    }

    private HBox createCostCenterActionButtons(CostCenterData costCenter) {
        HBox actionBox = new HBox();
        actionBox.setStyle("-fx-alignment: CENTER;");

        MenuButton menuBtn = createActionMenuButton();
        
        MenuItem editItem = new MenuItem("Edit");
        editItem.setOnAction(e -> editCostCenter(costCenter));
        
        MenuItem deleteItem = new MenuItem("Delete");
        deleteItem.setStyle("-fx-text-fill: #DC2626;");
        deleteItem.setOnAction(e -> confirmAndDeleteCostCenter(costCenter));

        menuBtn.getItems().addAll(editItem, deleteItem);
        actionBox.getChildren().add(menuBtn);
        return actionBox;
    }

    private HBox createExpenseTypeActionButtons(ExpenseTypeData expenseType) {
        HBox actionBox = new HBox();
        actionBox.setStyle("-fx-alignment: CENTER;");

        MenuButton menuBtn = createActionMenuButton();
        
        MenuItem editItem = new MenuItem("Edit");
        editItem.setOnAction(e -> editExpenseType(expenseType));
        
        MenuItem deleteItem = new MenuItem("Delete");
        deleteItem.setStyle("-fx-text-fill: #DC2626;");
        deleteItem.setOnAction(e -> confirmAndDeleteExpenseType(expenseType));

        menuBtn.getItems().addAll(editItem, deleteItem);
        actionBox.getChildren().add(menuBtn);
        return actionBox;
    }

    private MenuButton createActionMenuButton() {
        MenuButton menuBtn = new MenuButton("•••");
        menuBtn.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-text-fill: #9CA3AF; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 6 12; " +
            "-fx-cursor: hand; " +
            "-fx-letter-spacing: 2px;"
        );
        menuBtn.setOnMouseEntered(e -> menuBtn.setStyle(
            "-fx-background-color: #F3F4F6; " +
            "-fx-background-radius: 8; " +
            "-fx-text-fill: #374151; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 6 12; " +
            "-fx-cursor: hand; " +
            "-fx-letter-spacing: 2px;"
        ));
        menuBtn.setOnMouseExited(e -> menuBtn.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-text-fill: #9CA3AF; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 6 12; " +
            "-fx-cursor: hand; " +
            "-fx-letter-spacing: 2px;"
        ));
        return menuBtn;
    }

    // ============== LOAD ALL DATA ==============
    private void loadAllData() {
        loadCostCenters();
        loadExpenseTypes();
        loadInvoices();
    }

    // ============== FETCH DATA FROM API ==============
    private void loadCostCenters() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/cost-centers");
                if (response != null) {
                    List<CostCenterData> costCenters = parseCostCenters(response);
                    allCostCenters = costCenters;
                    Platform.runLater(() -> costCentersList.setAll(costCenters));
                }
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Error loading cost centers: " + e.getMessage()));
            }
        }).start();
    }

    private void loadExpenseTypes() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/expense-types");
                if (response != null) {
                    List<ExpenseTypeData> expenseTypes = parseExpenseTypes(response);
                    allExpenseTypes = expenseTypes;
                    Platform.runLater(() -> expenseTypesList.setAll(expenseTypes));
                }
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Error loading expense types: " + e.getMessage()));
            }
        }).start();
    }

    private void loadInvoices() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/invoices");
                if (response != null) {
                    List<InvoiceData> invoices = parseInvoices(response);
                    allInvoices = invoices;
                    Platform.runLater(() -> invoicesList.setAll(invoices));
                }
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Error loading invoices: " + e.getMessage()));
            }
        }).start();
    }

    // ============== HTTP HELPER METHODS (WITH JWT AUTH) ==============
    private String makeAuthenticatedGetRequest(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Content-Type", "application/json");

        // Add JWT Token for authentication
        String token = SessionManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        if (conn.getResponseCode() == 200) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
            reader.close();
            return extractDataFromResponse(response.toString());
        }
        return null;
    }

    private String makeAuthenticatedPostRequest(String urlString, String jsonPayload) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");

        String token = SessionManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = conn.getResponseCode();
        if (responseCode >= 200 && responseCode < 300) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
            reader.close();
            return response.toString();
        } else {
            // Read error response for debugging
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            StringBuilder errorResponse = new StringBuilder();
            String line;
            while ((line = errorReader.readLine()) != null) errorResponse.append(line);
            errorReader.close();
            System.err.println("API Error (" + responseCode + "): " + errorResponse.toString());
            return null;
        }
    }

    private String makeAuthenticatedPutRequest(String urlString, String jsonPayload) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("PUT");
        conn.setRequestProperty("Content-Type", "application/json");

        String token = SessionManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        conn.setDoOutput(true);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        if (conn.getResponseCode() == 200) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
            reader.close();
            return response.toString();
        }
        return null;
    }

    private String makeAuthenticatedDeleteRequest(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("DELETE");

        String token = SessionManager.getInstance().getToken();
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        return (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) ? "success" : null;
    }

    private String extractDataFromResponse(String response) {
        int dataStart = response.indexOf("\"data\":");
        if (dataStart == -1) return response;
        dataStart += 7;
        int depth = 0, dataEnd = dataStart;
        boolean inString = false;
        for (int i = dataStart; i < response.length(); i++) {
            char c = response.charAt(i);
            if (c == '"' && (i == 0 || response.charAt(i - 1) != '\\')) inString = !inString;
            if (!inString) {
                if (c == '[' || c == '{') depth++;
                else if (c == ']' || c == '}') depth--;
                if (depth == 0 && (c == ']' || c == '}')) {
                    dataEnd = i + 1;
                    break;
                }
            }
        }
        return response.substring(dataStart, dataEnd);
    }

    // ============== JSON PARSING METHODS ==============
    // NOTE: Backend returns DTO fields: id / name / description / createdAt / updatedAt / costCenterName / expenseTypeName
    // We parse those fields here (previously the UI expected costCenterId/expenseTypeId/invoiceId which broke everything).

    private List<CostCenterData> parseCostCenters(String json) {
        List<CostCenterData> list = new ArrayList<>();
        for (String obj : extractTopLevelObjects(json)) {
            int id = extractIntValue(obj, "id");
            String name = extractStringValue(obj, "name");
            String description = extractStringValue(obj, "description");
            String createdAt = extractStringValue(obj, "createdAt");
            if (id > 0 && name != null && !name.isEmpty()) {
                list.add(new CostCenterData(id, name, description, createdAt));
            }
        }
        return list;
    }

    private List<ExpenseTypeData> parseExpenseTypes(String json) {
        List<ExpenseTypeData> list = new ArrayList<>();
        for (String obj : extractTopLevelObjects(json)) {
            int id = extractIntValue(obj, "id");
            String name = extractStringValue(obj, "name");
            String description = extractStringValue(obj, "description");
            String costCenterName = extractStringValue(obj, "costCenterName");
            String date = extractStringValue(obj, "updatedAt");
            if (date.isEmpty()) date = extractStringValue(obj, "createdAt");

            if (id > 0 && name != null && !name.isEmpty()) {
                list.add(new ExpenseTypeData(id, name, description, costCenterName, date));
            }
        }
        return list;
    }

    private List<InvoiceData> parseInvoices(String json) {
        List<InvoiceData> list = new ArrayList<>();
        // Parse invoice objects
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
                    InvoiceData inv = parseSingleInvoice(obj);
                    if (inv != null) list.add(inv);
                    objStart = -1;
                }
            }
        }
        return list;
    }

    private InvoiceData parseSingleInvoice(String json) {
        try {
            int id = extractIntValue(json, "id");
            if (id == 0) id = extractIntValue(json, "invoiceId"); // backward compatibility

            String name = extractStringValue(json, "name");
            if (name.isEmpty()) name = extractStringValue(json, "customerName");

            // Backend DTO provides these directly
            String costCenter = extractStringValue(json, "costCenterName");
            if (costCenter.isEmpty()) costCenter = extractNestedValue(json, "costCenter", "name");

            String expenseType = extractStringValue(json, "expenseTypeName");
            if (expenseType.isEmpty()) expenseType = extractNestedValue(json, "expenseType", "name");

            String date = extractStringValue(json, "updatedAt");
            if (date.isEmpty()) date = extractStringValue(json, "createdAt");

            String status = extractStringValue(json, "paymentStatus");
            return new InvoiceData(id, name, costCenter, expenseType, date, status);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Extract objects from a JSON array string. Works even if `json` is already just the array data.
     */
    private List<String> extractTopLevelObjects(String json) {
        List<String> objects = new ArrayList<>();
        if (json == null || json.isBlank()) return objects;

        String src = json.trim();
        int arrStart = src.indexOf('[');
        int arrEnd = src.lastIndexOf(']');
        if (arrStart != -1 && arrEnd != -1 && arrEnd > arrStart) {
            src = src.substring(arrStart + 1, arrEnd);
        }

        int depth = 0;
        int start = -1;
        boolean inString = false;
        for (int i = 0; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '"' && (i == 0 || src.charAt(i - 1) != '\\')) {
                inString = !inString;
            }
            if (inString) continue;

            if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start != -1) {
                    objects.add(src.substring(start, i + 1));
                    start = -1;
                }
            }
        }
        return objects;
    }

    private String extractStringValue(String json, String key) {
        try {
            Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"");
            Matcher m = p.matcher(json);
            return m.find() ? m.group(1) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private int extractIntValue(String json, String key) {
        try {
            Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)");
            Matcher m = p.matcher(json);
            return m.find() ? Integer.parseInt(m.group(1)) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractNestedValue(String json, String parent, String child) {
        try {
            String parentPattern = "\"" + parent + "\"";
            int parentStart = json.indexOf(parentPattern);
            if (parentStart == -1) return "";

            int braceStart = json.indexOf('{', parentStart);
            if (braceStart == -1) return "";

            int depth = 0;
            int braceEnd = -1;
            boolean inString = false;
            for (int i = braceStart; i < json.length(); i++) {
                char c = json.charAt(i);
                if (c == '"' && (i == 0 || json.charAt(i - 1) != '\\')) inString = !inString;
                if (inString) continue;

                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        braceEnd = i;
                        break;
                    }
                }
            }
            if (braceEnd == -1) return "";

            String nested = json.substring(braceStart, braceEnd + 1);
            return extractStringValue(nested, child);
        } catch (Exception e) {
            return "";
        }
    }


    // ============== SEARCH FUNCTIONALITY ==============
    private void setupSearchListeners() {
        invoiceSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.isEmpty()) invoicesList.setAll(allInvoices);
        });
        costCenterSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.isEmpty()) costCentersList.setAll(allCostCenters);
        });
        expenseTypeSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.isEmpty()) expenseTypesList.setAll(allExpenseTypes);
        });
    }

    @FXML
    private void searchInvoices() {
        String query = invoiceSearchField.getText().toLowerCase();
        List<InvoiceData> filtered = allInvoices.stream()
                .filter(i -> i.getCustomerName().toLowerCase().contains(query) ||
                        i.getCostCenterName().toLowerCase().contains(query))
                .collect(Collectors.toList());
        invoicesList.setAll(filtered);
    }

    @FXML
    private void searchCostCenters() {
        String query = costCenterSearchField.getText().toLowerCase();
        List<CostCenterData> filtered = allCostCenters.stream()
                .filter(cc -> cc.getName().toLowerCase().contains(query))
                .collect(Collectors.toList());
        costCentersList.setAll(filtered);
    }

    @FXML
    private void searchExpenseTypes() {
        String query = expenseTypeSearchField.getText().toLowerCase();
        List<ExpenseTypeData> filtered = allExpenseTypes.stream()
                .filter(et -> et.getName().toLowerCase().contains(query))
                .collect(Collectors.toList());
        expenseTypesList.setAll(filtered);
    }

    // ============== ADD COST CENTER ==============
    @FXML
    private void showAddCostCenterDialog() {
        showCostCenterDialogFXML(null, null, null);
    }

    private void showCostCenterDialogFXML(Integer editId, String editName, String editDescription) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                getClass().getResource("/Pages/dialogs/CostCenterDialog.fxml")
            );
            VBox content = loader.load();
            controller.dialogs.CostCenterDialogController dialogController = loader.getController();

            if (editId != null && editId > 0) {
                dialogController.setEditData(editId, editName, editDescription);
            }

            Dialog<controller.dialogs.CostCenterDialogController.CostCenterResult> dialog = new Dialog<>();
            dialog.setTitle(editId != null && editId > 0 ? "Edit Cost Center" : "Add Cost Center");
            dialog.setHeaderText(null);

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(420);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF;");

            ButtonType saveButton = new ButtonType(
                editId != null && editId > 0 ? "Update" : "Add", 
                ButtonBar.ButtonData.OK_DONE
            );
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(saveButton).setStyle(
                "-fx-background-color: #2563EB; " +
                "-fx-text-fill: white; -fx-font-weight: 600; -fx-background-radius: 10; " +
                "-fx-padding: 12 24; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 10; -fx-padding: 12 24; -fx-cursor: hand;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButton) {
                    var validation = dialogController.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return dialogController.getResult();
                }
                return null;
            });

            dialog.showAndWait().ifPresent(result -> {
                if (result != null) {
                    if (result.id > 0) {
                        updateCostCenterInAPI(result.id, result.name, result.description);
                    } else {
                        addCostCenterToAPI(result.name, result.description);
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
        }
    }

    // ============== ADD EXPENSE TYPE ==============
    @FXML
    private void showAddExpenseTypeDialog() {
        showExpenseTypeDialogFXML(null, null, null, null);
    }

    private void showExpenseTypeDialogFXML(Integer editId, String editName, String editDescription, String editCostCenterName) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                getClass().getResource("/Pages/dialogs/ExpenseTypeDialog.fxml")
            );
            VBox content = loader.load();
            controller.dialogs.ExpenseTypeDialogController dialogController = loader.getController();

            // Convert cost centers
            List<controller.dialogs.ExpenseTypeDialogController.CostCenterItem> ccItems = 
                allCostCenters.stream()
                    .map(cc -> new controller.dialogs.ExpenseTypeDialogController.CostCenterItem(cc.getId(), cc.getName()))
                    .collect(Collectors.toList());

            dialogController.setCostCenters(ccItems);

            if (editId != null && editId > 0) {
                dialogController.setEditData(editId, editName, editDescription, editCostCenterName);
            }

            Dialog<controller.dialogs.ExpenseTypeDialogController.ExpenseTypeResult> dialog = new Dialog<>();
            dialog.setTitle(editId != null && editId > 0 ? "Edit Expense Type" : "Add Expense Type");
            dialog.setHeaderText(null);

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(420);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF;");

            ButtonType saveButton = new ButtonType(
                editId != null && editId > 0 ? "Update" : "Add", 
                ButtonBar.ButtonData.OK_DONE
            );
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(saveButton).setStyle(
                "-fx-background-color: #2563EB; " +
                "-fx-text-fill: white; -fx-font-weight: 600; -fx-background-radius: 10; " +
                "-fx-padding: 12 24; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 10; -fx-padding: 12 24; -fx-cursor: hand;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButton) {
                    var validation = dialogController.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return dialogController.getResult();
                }
                return null;
            });

            dialog.showAndWait().ifPresent(result -> {
                if (result != null) {
                    if (result.id > 0) {
                        updateExpenseTypeInAPI(result.id, result.name, result.costCenterId, result.description);
                    } else {
                        addExpenseTypeToAPI(result.name, result.costCenterId, result.description);
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
        }
    }

    // ============== API OPERATIONS ==============
    private void addCostCenterToAPI(String name, String description) {
        new Thread(() -> {
            try {
                // Escape special characters in JSON
                String escapedName = escapeJson(name);
                String escapedDesc = escapeJson(description);
                String json = "{\"name\": \"" + escapedName + "\", \"description\": \"" + escapedDesc + "\"}";
                System.out.println("Sending Cost Center JSON: " + json);
                
                String response = makeAuthenticatedPostRequest(API_BASE + "/cost-centers", json);
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Cost Center added successfully!");
                        loadCostCenters();
                    } else {
                        showError("Failed to add Cost Center. Check server logs.");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void addExpenseTypeToAPI(String name, int costCenterId, String description) {
        new Thread(() -> {
            try {
                String escapedName = escapeJson(name);
                String escapedDesc = escapeJson(description);
                String json = "{\"name\": \"" + escapedName + "\", \"description\": \"" + escapedDesc + "\", \"costCenterId\": " + costCenterId + "}";
                System.out.println("Sending Expense Type JSON: " + json);
                
                String response = makeAuthenticatedPostRequest(API_BASE + "/expense-types", json);
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Expense Type added successfully!");
                        loadExpenseTypes();
                    } else {
                        showError("Failed to add Expense Type. Check server logs.");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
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

    // ============== EDIT OPERATIONS ==============
    private void editCostCenter(CostCenterData costCenter) {
        showCostCenterDialogFXML(costCenter.getId(), costCenter.getName(), costCenter.getDescription());
    }

    private void editExpenseType(ExpenseTypeData expenseType) {
        showExpenseTypeDialogFXML(expenseType.getId(), expenseType.getName(), 
            expenseType.getDescription(), expenseType.getCostCenterName());
    }

    private void updateCostCenterInAPI(int id, String name, String description) {
        new Thread(() -> {
            try {
                String json = "{\"name\": \"" + name + "\", \"description\": \"" + description + "\"}";
                String response = makeAuthenticatedPutRequest(API_BASE + "/cost-centers/" + id, json);
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Cost Center updated!");
                        loadCostCenters();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void updateExpenseTypeInAPI(int id, String name, int costCenterId, String description) {
        new Thread(() -> {
            try {
                String json = "{\"name\": \"" + name + "\", \"description\": \"" + description + "\", \"costCenterId\": " + costCenterId + "}";
                String response = makeAuthenticatedPutRequest(API_BASE + "/expense-types/" + id, json);
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Expense Type updated!");
                        loadExpenseTypes();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    // ============== DELETE OPERATIONS ==============
    private void confirmAndDeleteInvoice(InvoiceData invoice) {
        if (showConfirmation("Delete Invoice?", "Are you sure you want to delete this invoice?")) {
            deleteInvoice(invoice);
        }
    }

    private void confirmAndDeleteCostCenter(CostCenterData costCenter) {
        if (showConfirmation("Delete Cost Center?", "Are you sure you want to delete this cost center?")) {
            deleteCostCenter(costCenter);
        }
    }

    private void confirmAndDeleteExpenseType(ExpenseTypeData expenseType) {
        if (showConfirmation("Delete Expense Type?", "Are you sure you want to delete this expense type?")) {
            deleteExpenseType(expenseType);
        }
    }

    private void deleteInvoice(InvoiceData invoice) {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedDeleteRequest(API_BASE + "/invoices/" + invoice.getInvoiceId());
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Invoice deleted!");
                        loadInvoices();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void deleteCostCenter(CostCenterData costCenter) {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedDeleteRequest(API_BASE + "/cost-centers/" + costCenter.getId());
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Cost Center deleted!");
                        loadCostCenters();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void deleteExpenseType(ExpenseTypeData expenseType) {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedDeleteRequest(API_BASE + "/expense-types/" + expenseType.getId());
                Platform.runLater(() -> {
                    if (response != null) {
                        showSuccess("Expense Type deleted!");
                        loadExpenseTypes();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Error: " + e.getMessage()));
            }
        }).start();
    }

    // ============== UPLOAD INVOICE DIALOG (FXML) ==============
    private File selectedFile = null;

    @FXML
    private void showUploadInvoiceDialog() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                getClass().getResource("/Pages/dialogs/UploadInvoiceDialog.fxml")
            );
            ScrollPane content = loader.load();
            controller.dialogs.UploadInvoiceDialogController dialogController = loader.getController();

            // Set data for dropdowns
            List<controller.dialogs.UploadInvoiceDialogController.CostCenterItem> ccItems = 
                allCostCenters.stream()
                    .map(cc -> new controller.dialogs.UploadInvoiceDialogController.CostCenterItem(cc.getId(), cc.getName()))
                    .collect(Collectors.toList());

            List<controller.dialogs.UploadInvoiceDialogController.ExpenseTypeItem> etItems = 
                allExpenseTypes.stream()
                    .map(et -> new controller.dialogs.UploadInvoiceDialogController.ExpenseTypeItem(
                        et.getId(), et.getName(), et.getCostCenterName()))
                    .collect(Collectors.toList());

            dialogController.setCostCenters(ccItems);
            dialogController.setExpenseTypes(etItems);

            Dialog<controller.dialogs.UploadInvoiceDialogController.UploadResult> dialog = new Dialog<>();
            dialog.setTitle("Upload Invoice");
            dialog.setHeaderText(null);

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(560);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF; -fx-padding: 0;");

            ButtonType uploadButton = new ButtonType("Upload Invoice", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(uploadButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(uploadButton).setStyle(
                "-fx-background-color: #2563EB; " +
                "-fx-text-fill: white; -fx-font-weight: 600; -fx-background-radius: 10; " +
                "-fx-padding: 12 28; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 10; -fx-padding: 12 24; -fx-cursor: hand; " +
                "-fx-border-color: #E2E8F0; -fx-border-radius: 10;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == uploadButton) {
                    var validation = dialogController.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return dialogController.getResult();
                }
                return null;
            });

            dialog.showAndWait().ifPresent(result -> {
                if (result != null) {
                    uploadInvoiceToAPI(
                        result.file,
                        result.name,
                        result.expenseTypeId,
                        result.paymentStatus,
                        result.transactionType,
                        result.amount,
                        result.description
                    );
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
        }
    }

    // ============== UPLOAD INVOICE TO API (MULTIPART) ==============
    private void uploadInvoiceToAPI(File file, String name, int expenseTypeId, String paymentStatus,
                                    String transactionType, double amount, String description) {
        new Thread(() -> {
            try {
                String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                // Correct endpoint: /invoices/uploaded (matches backend controller)
                URL url = new URL(API_BASE + "/invoices/uploaded");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                String token = SessionManager.getInstance().getToken();
                if (token != null && !token.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                try (OutputStream os = conn.getOutputStream();
                     PrintWriter writer = new PrintWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8), true)) {

                    // Add file part
                    writer.append("--").append(boundary).append("\r\n");
                    writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                            .append(file.getName()).append("\"\r\n");
                    writer.append("Content-Type: ").append(Files.probeContentType(file.toPath())).append("\r\n");
                    writer.append("\r\n");
                    writer.flush();
                    Files.copy(file.toPath(), os);
                    os.flush();
                    writer.append("\r\n");

                    // Add form fields
                    addFormField(writer, boundary, "name", name);
                    addFormField(writer, boundary, "expenseTypeId", String.valueOf(expenseTypeId));
                    addFormField(writer, boundary, "paymentStatus", paymentStatus);
                    addFormField(writer, boundary, "transactionType", transactionType);
                    addFormField(writer, boundary, "amount", String.valueOf(amount));
                    addFormField(writer, boundary, "description", description);

                    // End boundary
                    writer.append("--").append(boundary).append("--\r\n");
                    writer.flush();
                }

                int responseCode = conn.getResponseCode();
                Platform.runLater(() -> {
                    if (responseCode == 200 || responseCode == 201) {
                        showSuccess("Invoice uploaded successfully!");
                        loadInvoices();
                    } else {
                        showError("Failed to upload invoice. Error code: " + responseCode);
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Upload error: " + e.getMessage()));
            }
        }).start();
    }

    private void addFormField(PrintWriter writer, String boundary, String name, String value) {
        writer.append("--").append(boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"").append(name).append("\"\r\n");
        writer.append("\r\n");
        writer.append(value).append("\r\n");
    }

    // ============== INVOICE PREVIEW ==============
    private void previewInvoice(InvoiceData invoice) {
        // Show loading dialog
        Alert loadingAlert = new Alert(Alert.AlertType.INFORMATION);
        loadingAlert.setTitle("Loading");
        loadingAlert.setHeaderText(null);
        loadingAlert.setContentText("Loading invoice preview...");
        loadingAlert.show();

        new Thread(() -> {
            try {
                // Fetch file info from API
                String previewUrl = API_BASE + "/invoices/" + invoice.getInvoiceId() + "/preview";
                URL url = new URL(previewUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                String token = SessionManager.getInstance().getToken();
                if (token != null && !token.isEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                int responseCode = conn.getResponseCode();
                
                if (responseCode == 200) {
                    String contentType = conn.getContentType();
                    byte[] fileData = readAllBytes(conn.getInputStream());
                    
                    Platform.runLater(() -> {
                        loadingAlert.close();
                        showPreviewDialog(invoice, fileData, contentType);
                    });
                } else {
                    Platform.runLater(() -> {
                        loadingAlert.close();
                        showError("Could not load invoice preview. Status: " + responseCode);
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    loadingAlert.close();
                    showError("Preview error: " + e.getMessage());
                });
            }
        }).start();
    }

    private byte[] readAllBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[8192];
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        buffer.flush();
        return buffer.toByteArray();
    }

    private void showPreviewDialog(InvoiceData invoice, byte[] fileData, String contentType) {
        Stage previewStage = new Stage();
        previewStage.initModality(Modality.APPLICATION_MODAL);
        previewStage.setTitle("Preview - " + invoice.getCustomerName());

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #FFFFFF;");

        // Header
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 20, 16, 20));
        header.setStyle("-fx-background-color: #F9FAFB; -fx-border-color: transparent transparent #E5E7EB transparent; -fx-border-width: 0 0 1 0;");

        Label titleLabel = new Label(invoice.getCustomerName());
        titleLabel.setStyle("-fx-text-fill: #111827; -fx-font-size: 16; -fx-font-weight: bold;");

        Label statusLabel = new Label(invoice.getStatus());
        if (invoice.getStatus().equalsIgnoreCase("PAID")) {
            statusLabel.setStyle("-fx-background-color: #D1FAE5; -fx-text-fill: #065F46; -fx-padding: 4 10; -fx-background-radius: 10; -fx-font-weight: 600; -fx-font-size: 11;");
        } else {
            statusLabel.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-padding: 4 10; -fx-background-radius: 10; -fx-font-weight: 600; -fx-font-size: 11;");
        }

        // Spacer
        Label spacer = new Label("");
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        // Open in system button (for PDFs)
        Button openSystemBtn = new Button("Open in Viewer");
        openSystemBtn.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-padding: 8 16; -fx-background-radius: 6; -fx-font-weight: 600; -fx-cursor: hand;");
        openSystemBtn.setOnAction(e -> openInSystemViewer(invoice, fileData, contentType));

        // Download button
        Button downloadBtn = new Button("Download");
        downloadBtn.setStyle("-fx-background-color: #FFFFFF; -fx-text-fill: #374151; -fx-padding: 8 16; -fx-background-radius: 6; -fx-font-weight: 500; -fx-border-color: #D1D5DB; -fx-border-width: 1; -fx-border-radius: 6; -fx-cursor: hand;");
        downloadBtn.setOnAction(e -> downloadInvoiceFile(invoice, fileData, contentType));

        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.setStyle("-fx-background-color: #F3F4F6; -fx-text-fill: #374151; -fx-padding: 8 16; -fx-background-radius: 6; -fx-font-weight: 500; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> previewStage.close());

        header.getChildren().addAll(titleLabel, statusLabel, spacer, openSystemBtn, downloadBtn, closeBtn);
        root.setTop(header);

        // Content area
        StackPane contentPane = new StackPane();
        contentPane.setStyle("-fx-background-color: #F3F4F6; -fx-padding: 20;");

        if (contentType != null && contentType.contains("image")) {
            // Display image
            try {
                Image image = new Image(new ByteArrayInputStream(fileData));
                ImageView imageView = new ImageView(image);
                imageView.setPreserveRatio(true);
                imageView.setFitWidth(750);
                imageView.setFitHeight(550);

                ScrollPane scrollPane = new ScrollPane(imageView);
                scrollPane.setFitToWidth(true);
                scrollPane.setFitToHeight(true);
                scrollPane.setStyle("-fx-background-color: #FFFFFF; -fx-background: #FFFFFF; -fx-background-radius: 8;");
                contentPane.getChildren().add(scrollPane);
            } catch (Exception e) {
                showPreviewFallback(contentPane, "image", invoice);
            }
        } else if (contentType != null && contentType.contains("pdf")) {
            // Show PDF info with option to open externally
            showPreviewFallback(contentPane, "PDF", invoice);
        } else {
            showPreviewFallback(contentPane, "file", invoice);
        }

        root.setCenter(contentPane);

        Scene scene = new Scene(root, 850, 600);
        previewStage.setScene(scene);
        previewStage.show();
    }

    private void showPreviewFallback(StackPane contentPane, String fileType, InvoiceData invoice) {
        VBox fallbackBox = new VBox(16);
        fallbackBox.setAlignment(Pos.CENTER);
        fallbackBox.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 12; -fx-padding: 40;");
        fallbackBox.setMaxWidth(400);
        fallbackBox.setMaxHeight(250);

        Label iconLabel = new Label(fileType.equals("PDF") ? "📄" : "📁");
        iconLabel.setStyle("-fx-font-size: 48;");

        Label titleLabel = new Label(fileType.toUpperCase() + " File");
        titleLabel.setStyle("-fx-text-fill: #111827; -fx-font-size: 18; -fx-font-weight: bold;");

        Label descLabel = new Label("Click 'Open in Viewer' to view this file\nor 'Download' to save it to your computer.");
        descLabel.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 13; -fx-text-alignment: center;");
        descLabel.setWrapText(true);

        fallbackBox.getChildren().addAll(iconLabel, titleLabel, descLabel);
        contentPane.getChildren().add(fallbackBox);
    }

    private void openInSystemViewer(InvoiceData invoice, byte[] fileData, String contentType) {
        try {
            // Determine file extension
            String extension = ".pdf";
            if (contentType != null) {
                if (contentType.contains("png")) extension = ".png";
                else if (contentType.contains("jpeg") || contentType.contains("jpg")) extension = ".jpg";
                else if (contentType.contains("pdf")) extension = ".pdf";
            }

            // Create temp file
            String fileName = invoice.getCustomerName().replaceAll("[^a-zA-Z0-9]", "_");
            File tempFile = File.createTempFile("invoice_" + fileName + "_", extension);
            tempFile.deleteOnExit();

            // Write data to temp file
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(fileData);
            }

            // Open with system default application
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(tempFile);
            } else {
                // Fallback for systems without Desktop support
                String os = System.getProperty("os.name").toLowerCase();
                ProcessBuilder pb;
                if (os.contains("win")) {
                    pb = new ProcessBuilder("cmd", "/c", "start", "", tempFile.getAbsolutePath());
                } else if (os.contains("mac")) {
                    pb = new ProcessBuilder("open", tempFile.getAbsolutePath());
                } else {
                    pb = new ProcessBuilder("xdg-open", tempFile.getAbsolutePath());
                }
                pb.start();
            }

        } catch (Exception e) {
            e.printStackTrace();
            showError("Could not open file: " + e.getMessage());
        }
    }

    private void downloadInvoiceFile(InvoiceData invoice, byte[] fileData, String contentType) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Invoice File");

        // Set file extension based on content type
        String extension = ".pdf";
        if (contentType != null) {
            if (contentType.contains("png")) extension = ".png";
            else if (contentType.contains("jpeg") || contentType.contains("jpg")) extension = ".jpg";
            else if (contentType.contains("pdf")) extension = ".pdf";
        }

        fileChooser.setInitialFileName(invoice.getCustomerName().replaceAll("[^a-zA-Z0-9]", "_") + extension);

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(fileData);
                showSuccess("File saved successfully to: " + file.getAbsolutePath());
            } catch (IOException e) {
                showError("Could not save file: " + e.getMessage());
            }
        }
    }


    // ============== ALERT DIALOGS ==============
    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert.showAndWait().get() == ButtonType.OK;
    }

    // ============== DATA CLASSES ==============
    public static class InvoiceData {
        private int invoiceId;
        private String customerName;
        private String costCenterName;
        private String expenseTypeName;
        private String dateModified;
        private String status;

        public InvoiceData(int invoiceId, String customerName, String costCenterName,
                           String expenseTypeName, String dateModified, String status) {
            this.invoiceId = invoiceId;
            this.customerName = customerName != null ? customerName : "";
            this.costCenterName = costCenterName != null ? costCenterName : "";
            this.expenseTypeName = expenseTypeName != null ? expenseTypeName : "";
            this.dateModified = dateModified != null ? dateModified : "";
            this.status = status != null ? status : "PENDING";
        }

        public int getInvoiceId() { return invoiceId; }
        public String getCustomerName() { return customerName; }
        public String getCostCenterName() { return costCenterName; }
        public String getExpenseTypeName() { return expenseTypeName; }
        public String getDateModified() { return dateModified; }
        public String getStatus() { return status; }
    }

    public static class CostCenterData {
        private int id;
        private String name;
        private String description;
        private String dateCreated;

        public CostCenterData(int id, String name, String description, String dateCreated) {
            this.id = id;
            this.name = name != null ? name : "";
            this.description = description != null ? description : "";
            this.dateCreated = dateCreated != null ? dateCreated : "";
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getDateCreated() { return dateCreated; }
    }

    public static class ExpenseTypeData {
        private int id;
        private String name;
        private String description;
        private String costCenterName;
        private String dateModified;

        public ExpenseTypeData(int id, String name, String description, String costCenterName, String dateModified) {
            this.id = id;
            this.name = name != null ? name : "";
            this.description = description != null ? description : "";
            this.costCenterName = costCenterName != null ? costCenterName : "";
            this.dateModified = dateModified != null ? dateModified : "";
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getCostCenterName() { return costCenterName; }
        public String getDateModified() { return dateModified; }
    }
}