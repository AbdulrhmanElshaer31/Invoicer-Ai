package controller;

import controller.dialogs.DialogHelper;
import controller.dialogs.UploadInvoiceDialogController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * HomeController - Handles the home page with upload area, stats, and recent invoices
 * Uses the same Upload Dialog as Management page for consistency
 */
public class HomeController implements Initializable {

    // Upload Area
    @FXML private StackPane uploadArea;
    @FXML private Button browseButton;
    
    // Stats
    @FXML private Label totalInvoicesLabel;
    @FXML private Label uploadedLabel;
    @FXML private Label pendingLabel;
    
    // Recent Table
    @FXML private TableView<RecentInvoice> recentTable;
    @FXML private TableColumn<RecentInvoice, String> invoiceNameCol;
    @FXML private TableColumn<RecentInvoice, String> costCenterCol;
    @FXML private TableColumn<RecentInvoice, String> expenseTypeCol;
    @FXML private TableColumn<RecentInvoice, String> dateCol;
    @FXML private TableColumn<RecentInvoice, String> statusCol;
    
    @FXML private Button viewAllButton;

    private static final String API_BASE = "http://localhost:8080/api";
    private final Gson gson = new Gson();
    private ObservableList<RecentInvoice> recentInvoices = FXCollections.observableArrayList();

    // Cache for Cost Centers and Expense Types (for dialog)
    private List<CostCenterData> allCostCenters = new ArrayList<>();
    private List<ExpenseTypeData> allExpenseTypes = new ArrayList<>();

    // Avoid opening dialog before data is ready
    private volatile boolean loadingLookups = false;
    private volatile File pendingUploadFile = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();
        setupUploadArea();
        setupViewAllButton();
        refreshHome();
    }

    /**
     * Refresh all data on the Home page
     */
    @FXML
    private void handleRefreshHome() {
        refreshHome();
    }

    private void refreshHome() {
        loadCostCentersAndExpenseTypes();
        loadStats();
        loadRecentInvoices();
    }

    private void setupTable() {
        if (invoiceNameCol != null) {
            invoiceNameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        }
        if (costCenterCol != null) {
            costCenterCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCostCenter()));
        }
        if (expenseTypeCol != null) {
            expenseTypeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getExpenseType()));
        }
        if (dateCol != null) {
            dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDate()));
        }
        if (statusCol != null) {
            statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));
            // Add status styling
            statusCol.setCellFactory(column -> new TableCell<RecentInvoice, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.equalsIgnoreCase("PAID")) {
                            setStyle("-fx-background-color: #D1FAE5; -fx-text-fill: #065F46; -fx-background-radius: 6; -fx-padding: 4 10; -fx-font-weight: bold; -fx-font-size: 11;");
                        } else if (item.equalsIgnoreCase("UNPAID") || item.equalsIgnoreCase("PENDING")) {
                            setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-background-radius: 6; -fx-padding: 4 10; -fx-font-weight: bold; -fx-font-size: 11;");
                        } else {
                            setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-background-radius: 6; -fx-padding: 4 10; -fx-font-weight: bold; -fx-font-size: 11;");
                        }
                    }
                }
            });
        }
        if (recentTable != null) {
            recentTable.setItems(recentInvoices);
        }
    }

    private void setupViewAllButton() {
        if (viewAllButton != null) {
            viewAllButton.setOnAction(e -> navigateToManagement());
        }
    }

    private void navigateToManagement() {
        try {
            // Find the main BorderPane and load management page
            BorderPane mainPane = (BorderPane) viewAllButton.getScene().lookup("#mainBorderPane");
            if (mainPane != null) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/Pages/in-manegar/in-manegar.fxml"));
                mainPane.setCenter(loader.load());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupUploadArea() {
        // NOTE: browseButton already wired in FXML (onAction="#handleBrowseFiles").
        // We only add drag & drop + click-to-browse on the whole area.
        if (uploadArea != null) {
            uploadArea.setOnMouseClicked(e -> handleBrowseFiles());

            uploadArea.setOnDragOver(event -> {
                if (event.getDragboard().hasFiles()) {
                    event.acceptTransferModes(javafx.scene.input.TransferMode.COPY);
                    uploadArea.setStyle("-fx-background-color: linear-gradient(to bottom, #EFF6FF, #DBEAFE); -fx-border-color: #2563EB; -fx-border-width: 2px; -fx-border-style: dashed; -fx-border-radius: 12px; -fx-background-radius: 12px;");
                }
                event.consume();
            });

            uploadArea.setOnDragExited(event -> {
                uploadArea.setStyle("");
                event.consume();
            });

            uploadArea.setOnDragDropped(event -> {
                var db = event.getDragboard();
                boolean success = false;
                if (db.hasFiles()) {
                    File file = db.getFiles().get(0);
                    showUploadDialog(file);
                    success = true;
                }
                event.setDropCompleted(success);
                event.consume();
            });
        }
    }

    /**
     * Show the Upload Invoice Dialog (same as Management page)
     */
    private void showUploadDialog(File preselectedFile) {
        // Ensure lookup data is loaded before opening dialog
        if (allCostCenters == null || allCostCenters.isEmpty() || allExpenseTypes == null || allExpenseTypes.isEmpty()) {
            pendingUploadFile = preselectedFile;
            if (!loadingLookups) {
                loadingLookups = true;
                loadCostCentersAndExpenseTypes(() -> Platform.runLater(() -> {
                    loadingLookups = false;
                    File file = pendingUploadFile;
                    pendingUploadFile = null;
                    showUploadDialog(file);
                }));
            }
            return;
        }

        // Pass data directly - already implements DialogHelper interfaces
        List<DialogHelper.CostCenterData> ccData = new ArrayList<>(allCostCenters);
        List<DialogHelper.ExpenseTypeData> etData = new ArrayList<>(allExpenseTypes);

        Optional<UploadInvoiceDialogController.UploadResult> result =
                DialogHelper.showUploadInvoiceDialog(ccData, etData, preselectedFile);

        result.ifPresent(uploadResult -> uploadInvoice(
                uploadResult.file,
                uploadResult.name,
                uploadResult.expenseTypeId,
                uploadResult.paymentStatus,
                uploadResult.transactionType,
                uploadResult.amount,
                uploadResult.description
        ));
    }

    @FXML
    private void handleBrowseFiles() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Invoice Files");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("All Supported", "*.pdf", "*.jpg", "*.jpeg", "*.png"),
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
            new FileChooser.ExtensionFilter("Image Files", "*.jpg", "*.jpeg", "*.png")
        );

        Stage stage = (Stage) browseButton.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);
        
        if (file != null) {
            showUploadDialog(file);
        }
    }

    private void loadCostCentersAndExpenseTypes() {
        loadCostCentersAndExpenseTypes(null);
    }

    private void loadCostCentersAndExpenseTypes(Runnable onDone) {
        new Thread(() -> {
            boolean ok = true;
            try {
                // Load Cost Centers
                String ccResponse = makeAuthenticatedGetRequest(API_BASE + "/cost-centers");
                if (ccResponse != null) {
                    allCostCenters = parseCostCenters(ccResponse);
                } else {
                    ok = false;
                }

                // Load Expense Types
                String etResponse = makeAuthenticatedGetRequest(API_BASE + "/expense-types");
                if (etResponse != null) {
                    allExpenseTypes = parseExpenseTypes(etResponse);
                } else {
                    ok = false;
                }
            } catch (Exception e) {
                ok = false;
                e.printStackTrace();
            } finally {
                if (!ok) {
                    Platform.runLater(() -> showError("Session Error, Can't Download CC-ET"));
                }
                if (onDone != null) onDone.run();
            }
        }).start();
    }

    private List<CostCenterData> parseCostCenters(String json) {
        List<CostCenterData> list = new ArrayList<>();
        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);
            if (root == null || !root.has("data") || !root.get("data").isJsonArray()) return list;

            JsonArray data = root.getAsJsonArray("data");
            for (JsonElement el : data) {
                if (!el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();
                int id = obj.has("id") && !obj.get("id").isJsonNull() ? obj.get("id").getAsInt() : 0;
                String name = obj.has("name") && !obj.get("name").isJsonNull() ? obj.get("name").getAsString() : "";
                if (id > 0 && !name.isBlank()) {
                    list.add(new CostCenterData(id, name));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private List<ExpenseTypeData> parseExpenseTypes(String json) {
        List<ExpenseTypeData> list = new ArrayList<>();
        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);
            if (root == null || !root.has("data") || !root.get("data").isJsonArray()) return list;

            JsonArray data = root.getAsJsonArray("data");
            for (JsonElement el : data) {
                if (!el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();

                int id = obj.has("id") && !obj.get("id").isJsonNull() ? obj.get("id").getAsInt() : 0;
                String name = obj.has("name") && !obj.get("name").isJsonNull() ? obj.get("name").getAsString() : "";

                String costCenterName = "";
                if (obj.has("costCenterName") && !obj.get("costCenterName").isJsonNull()) {
                    costCenterName = obj.get("costCenterName").getAsString();
                } else if (obj.has("costCenter") && obj.get("costCenter").isJsonObject()) {
                    JsonObject cc = obj.getAsJsonObject("costCenter");
                    if (cc.has("name") && !cc.get("name").isJsonNull()) costCenterName = cc.get("name").getAsString();
                }

                if (id > 0 && !name.isBlank()) {
                    list.add(new ExpenseTypeData(id, name, costCenterName));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private int extractIntValue(String json, String key) {
        try {
            String pattern = "\"" + key + "\":\\s*";
            int start = json.indexOf(pattern);
            if (start == -1) return 0;
            start += pattern.length();
            while (start < json.length() && !Character.isDigit(json.charAt(start)) && json.charAt(start) != '-') {
                start++;
            }
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
                end++;
            }
            return Integer.parseInt(json.substring(start, end));
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractStringValue(String json, String key) {
        try {
            String pattern = "\"" + key + "\":\\s*\"";
            int start = json.indexOf(pattern);
            if (start == -1) return "";
            start += pattern.length();
            int end = json.indexOf("\"", start);
            return end > start ? json.substring(start, end) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private void uploadInvoice(File file, String name, int expenseTypeId, String paymentStatus,
                               String transactionType, double amount, String description) {
        new Thread(() -> {
            try {
                String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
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

                    // File part
                    writer.append("--").append(boundary).append("\r\n");
                    writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                            .append(file.getName()).append("\"\r\n");
                    String contentType = Files.probeContentType(file.toPath());
                    writer.append("Content-Type: ").append(contentType != null ? contentType : "application/octet-stream").append("\r\n");
                    writer.append("\r\n");
                    writer.flush();
                    Files.copy(file.toPath(), os);
                    os.flush();
                    writer.append("\r\n");

                    // Form fields
                    addFormField(writer, boundary, "name", name);
                    addFormField(writer, boundary, "expenseTypeId", String.valueOf(expenseTypeId));
                    addFormField(writer, boundary, "paymentStatus", paymentStatus);
                    addFormField(writer, boundary, "transactionType", transactionType);
                    addFormField(writer, boundary, "amount", String.valueOf(amount));
                    addFormField(writer, boundary, "description", description != null ? description : "");

                    writer.append("--").append(boundary).append("--\r\n");
                    writer.flush();
                }

                int responseCode = conn.getResponseCode();
                Platform.runLater(() -> {
                    if (responseCode == 200 || responseCode == 201) {
                        showSuccess("Invoice uploaded successfully!");
                        loadStats();
                        loadRecentInvoices();
                    } else {
                        showError("Upload failed. Error code: " + responseCode);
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

    private void loadStats() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/invoices");
                if (response != null) {
                    int total = countArrayItems(response);
                    int unpaid = countByStatus(response, "UNPAID") + countByStatus(response, "PENDING");
                    int paid = countByStatus(response, "PAID");
                    
                    Platform.runLater(() -> {
                        if (totalInvoicesLabel != null) totalInvoicesLabel.setText(String.valueOf(total));
                        if (uploadedLabel != null) uploadedLabel.setText(String.valueOf(paid));
                        if (pendingLabel != null) pendingLabel.setText(String.valueOf(unpaid));
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
    
    private int countArrayItems(String json) {
        if (json == null || json.isEmpty() || json.equals("[]")) return 0;
        int count = 0;
        int depth = 0;
        for (char c : json.toCharArray()) {
            if (c == '{') {
                if (depth == 0) count++;
                depth++;
            } else if (c == '}') {
                depth--;
            }
        }
        return count;
    }
    
    private int countByStatus(String json, String status) {
        int count = 0;
        String pattern = "\"paymentStatus\":\"" + status + "\"";
        int index = 0;
        while ((index = json.indexOf(pattern, index)) != -1) {
            count++;
            index += pattern.length();
        }
        return count;
    }

    private void loadRecentInvoices() {
        new Thread(() -> {
            try {
                String response = makeAuthenticatedGetRequest(API_BASE + "/invoices");
                
                if (response != null) {
                    List<RecentInvoice> invoices = parseInvoiceList(response, 3);
                    Platform.runLater(() -> recentInvoices.setAll(invoices));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
    
    private List<RecentInvoice> parseInvoiceList(String json, int limit) {
        List<RecentInvoice> invoices = new ArrayList<>();
        if (json == null || json.isEmpty() || json.equals("[]")) return invoices;
        
        int start = json.indexOf("[");
        int end = json.lastIndexOf("]");
        if (start == -1 || end == -1) return invoices;
        
        String arrayContent = json.substring(start + 1, end);
        int depth = 0;
        int objStart = -1;
        
        for (int i = 0; i < arrayContent.length() && invoices.size() < limit; i++) {
            char c = arrayContent.charAt(i);
            if (c == '{') {
                if (depth == 0) objStart = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && objStart != -1) {
                    String objJson = arrayContent.substring(objStart, i + 1);
                    RecentInvoice invoice = parseInvoice(objJson);
                    if (invoice != null) {
                        invoices.add(invoice);
                    }
                    objStart = -1;
                }
            }
        }
        return invoices;
    }

    private RecentInvoice parseInvoice(String json) {
        try {
            String name = extractValue(json, "name");
            if (name == null || name.isEmpty()) {
                name = extractValue(json, "customerName");
            }

            String costCenter = extractValue(json, "costCenterName");
            if (costCenter == null || costCenter.isEmpty()) {
                costCenter = extractNestedValue(json, "costCenter", "name");
            }

            String expenseType = extractValue(json, "expenseTypeName");
            if (expenseType == null || expenseType.isEmpty()) {
                expenseType = extractNestedValue(json, "expenseType", "name");
            }

            String date = extractValue(json, "updatedAt");
            if (date == null || date.isEmpty()) {
                date = extractValue(json, "createdAt");
            }
            if (date != null && date.length() > 10) {
                date = date.substring(0, 10);
            }

            String status = extractValue(json, "paymentStatus");
            if (status == null || status.isEmpty()) {
                status = "UNPAID";
            }

            return new RecentInvoice(
                    name != null && !name.isEmpty() ? name : "Unknown",
                    costCenter != null && !costCenter.isEmpty() ? costCenter : "-",
                    expenseType != null && !expenseType.isEmpty() ? expenseType : "-",
                    date != null && !date.isEmpty() ? date : "-",
                    status
            );
        } catch (Exception e) {
            return null;
        }
    }

    private String extractValue(String json, String key) {
        String pattern = "\"" + key + "\":";
        int start = json.indexOf(pattern);
        if (start == -1) return null;
        start += pattern.length();
        
        // Skip whitespace
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        
        if (start >= json.length()) return null;
        
        char firstChar = json.charAt(start);
        if (firstChar == '"') {
            start++;
            int end = json.indexOf("\"", start);
            if (end > start) {
                return json.substring(start, end);
            }
        } else if (firstChar == 'n') {
            return null; // null value
        } else {
            // Number or boolean
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') {
                end++;
            }
            return json.substring(start, end).trim();
        }
        return null;
    }
    
    private String extractNestedValue(String json, String objectKey, String valueKey) {
        int objStart = json.indexOf("\"" + objectKey + "\"");
        if (objStart == -1) return null;
        
        int braceStart = json.indexOf("{", objStart);
        if (braceStart == -1) return null;
        
        int braceEnd = braceStart + 1;
        int depth = 1;
        while (braceEnd < json.length() && depth > 0) {
            char c = json.charAt(braceEnd);
            if (c == '{') depth++;
            else if (c == '}') depth--;
            braceEnd++;
        }
        
        if (depth != 0) return null;
        
        String nestedJson = json.substring(braceStart, braceEnd);
        return extractValue(nestedJson, valueKey);
    }

    private String makeAuthenticatedGetRequest(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");

            String token = SessionManager.getInstance().getToken();
            if (token != null && !token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();
                return response.toString();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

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

    // ==================== Data Classes ====================

    public static class CostCenterData implements DialogHelper.CostCenterData {
        private final int id;
        private final String name;

        public CostCenterData(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public int getId() { return id; }
        @Override
        public String getName() { return name; }
    }

    public static class ExpenseTypeData implements DialogHelper.ExpenseTypeData {
        private final int id;
        private final String name;
        private final String costCenterName;

        public ExpenseTypeData(int id, String name, String costCenterName) {
            this.id = id;
            this.name = name;
            this.costCenterName = costCenterName;
        }

        @Override
        public int getId() { return id; }
        @Override
        public String getName() { return name; }
        @Override
        public String getCostCenterName() { return costCenterName; }
    }

    public static class RecentInvoice {
        private final String name;
        private final String costCenter;
        private final String expenseType;
        private final String date;
        private final String status;

        public RecentInvoice(String name, String costCenter, String expenseType, String date, String status) {
            this.name = name;
            this.costCenter = costCenter;
            this.expenseType = expenseType;
            this.date = date;
            this.status = status;
        }

        public String getName() { return name; }
        public String getCostCenter() { return costCenter; }
        public String getExpenseType() { return expenseType; }
        public String getDate() { return date; }
        public String getStatus() { return status; }
    }
}
