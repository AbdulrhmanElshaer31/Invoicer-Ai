package controller.dialogs;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.collections.FXCollections;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Controller for Upload Invoice Dialog
 */
public class UploadInvoiceDialogController implements Initializable {

    @FXML private TextField filePathField;
    @FXML private Button browseBtn;
    @FXML private HBox fileInfoBox;
    @FXML private Label fileIconLabel;
    @FXML private Label fileNameLabel;
    @FXML private Label fileSizeLabel;
    @FXML private TextField nameField;
    @FXML private ComboBox<CostCenterItem> costCenterCombo;
    @FXML private ComboBox<ExpenseTypeItem> expenseTypeCombo;
    @FXML private ComboBox<String> paymentStatusCombo;
    @FXML private ComboBox<String> transactionTypeCombo;
    @FXML private TextField amountField;
    @FXML private TextArea descriptionArea;

    private File selectedFile;
    private List<CostCenterItem> allCostCenters;
    private List<ExpenseTypeItem> allExpenseTypes;
    private Consumer<UploadResult> onUploadCallback;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Setup payment status options
        paymentStatusCombo.getItems().addAll("PAID", "UNPAID");
        
        // Setup transaction type options
        transactionTypeCombo.getItems().addAll("DEBIT", "CREDIT");

        // Setup combo box cell factories
        setupCostCenterCombo();
        setupExpenseTypeCombo();

        // Filter expense types when cost center changes
        costCenterCombo.setOnAction(e -> filterExpenseTypes());
    }

    private void setupCostCenterCombo() {
        costCenterCombo.setCellFactory(lv -> new ListCell<CostCenterItem>() {
            @Override
            protected void updateItem(CostCenterItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        costCenterCombo.setButtonCell(new ListCell<CostCenterItem>() {
            @Override
            protected void updateItem(CostCenterItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
    }

    private void setupExpenseTypeCombo() {
        expenseTypeCombo.setCellFactory(lv -> new ListCell<ExpenseTypeItem>() {
            @Override
            protected void updateItem(ExpenseTypeItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        expenseTypeCombo.setButtonCell(new ListCell<ExpenseTypeItem>() {
            @Override
            protected void updateItem(ExpenseTypeItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
    }

    private void filterExpenseTypes() {
        CostCenterItem selected = costCenterCombo.getValue();
        if (selected != null && allExpenseTypes != null) {
            List<ExpenseTypeItem> filtered = allExpenseTypes.stream()
                    .filter(et -> et.getCostCenterName().equalsIgnoreCase(selected.getName()))
                    .collect(Collectors.toList());
            expenseTypeCombo.setItems(FXCollections.observableArrayList(
                    filtered.isEmpty() ? allExpenseTypes : filtered
            ));
            expenseTypeCombo.setValue(null);
        }
    }

    public void setCostCenters(List<CostCenterItem> costCenters) {
        this.allCostCenters = costCenters;
        costCenterCombo.setItems(FXCollections.observableArrayList(costCenters));
    }

    public void setExpenseTypes(List<ExpenseTypeItem> expenseTypes) {
        this.allExpenseTypes = expenseTypes;
        expenseTypeCombo.setItems(FXCollections.observableArrayList(expenseTypes));
    }

    @FXML
    private void handleBrowse() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Invoice File");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("All Supported", "*.pdf", "*.jpg", "*.jpeg", "*.png"),
                new FileChooser.ExtensionFilter("PDF Files", "*.pdf"),
                new FileChooser.ExtensionFilter("Image Files", "*.jpg", "*.jpeg", "*.png")
        );

        Stage stage = (Stage) browseBtn.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);
        
        if (file != null) {
            selectedFile = file;
            filePathField.setText(file.getName());
            
            // Show file info
            fileInfoBox.setVisible(true);
            fileInfoBox.setManaged(true);
            fileNameLabel.setText(file.getName());
            fileSizeLabel.setText(formatFileSize(file.length()));
            
            // Auto-fill name if empty
            if (nameField.getText().isEmpty()) {
                nameField.setText(file.getName().replaceFirst("[.][^.]+$", ""));
            }
        }
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    public void setData(List<CostCenterItem> costCenters, List<ExpenseTypeItem> expenseTypes) {
        this.allCostCenters = costCenters;
        this.allExpenseTypes = expenseTypes;
        
        costCenterCombo.setItems(FXCollections.observableArrayList(costCenters));
        expenseTypeCombo.setItems(FXCollections.observableArrayList(expenseTypes));
    }

    public void setFile(File file) {
        if (file != null) {
            this.selectedFile = file;
            filePathField.setText(file.getName());
            fileInfoBox.setVisible(true);
            fileInfoBox.setManaged(true);
            fileNameLabel.setText(file.getName());
            fileSizeLabel.setText(formatFileSize(file.length()));
            nameField.setText(file.getName().replaceFirst("[.][^.]+$", ""));
        }
    }

    public void setOnUploadCallback(Consumer<UploadResult> callback) {
        this.onUploadCallback = callback;
    }

    public ValidationResult validate() {
        if (selectedFile == null) {
            return new ValidationResult(false, "Please select a file to upload.");
        }
        if (nameField.getText().trim().isEmpty()) {
            return new ValidationResult(false, "Please enter an invoice name.");
        }
        if (expenseTypeCombo.getValue() == null) {
            return new ValidationResult(false, "Please select an expense type.");
        }
        if (paymentStatusCombo.getValue() == null) {
            return new ValidationResult(false, "Please select a payment status.");
        }
        if (transactionTypeCombo.getValue() == null) {
            return new ValidationResult(false, "Please select a transaction type.");
        }
        
        // Validate amount
        if (!amountField.getText().isEmpty()) {
            try {
                Double.parseDouble(amountField.getText());
            } catch (NumberFormatException e) {
                return new ValidationResult(false, "Please enter a valid amount.");
            }
        }
        
        return new ValidationResult(true, null);
    }

    public UploadResult getResult() {
        double amount = 0.0;
        if (!amountField.getText().isEmpty()) {
            try {
                amount = Double.parseDouble(amountField.getText());
            } catch (NumberFormatException ignored) {}
        }

        return new UploadResult(
                selectedFile,
                nameField.getText().trim(),
                expenseTypeCombo.getValue().getId(),
                paymentStatusCombo.getValue(),
                transactionTypeCombo.getValue(),
                amount,
                descriptionArea.getText()
        );
    }

    // Inner classes for data transfer
    public static class CostCenterItem {
        private final int id;
        private final String name;

        public CostCenterItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() { return id; }
        public String getName() { return name; }
    }

    public static class ExpenseTypeItem {
        private final int id;
        private final String name;
        private final String costCenterName;

        public ExpenseTypeItem(int id, String name, String costCenterName) {
            this.id = id;
            this.name = name;
            this.costCenterName = costCenterName;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public String getCostCenterName() { return costCenterName; }
    }

    public static class UploadResult {
        public final File file;
        public final String name;
        public final int expenseTypeId;
        public final String paymentStatus;
        public final String transactionType;
        public final double amount;
        public final String description;

        public UploadResult(File file, String name, int expenseTypeId, 
                          String paymentStatus, String transactionType, 
                          double amount, String description) {
            this.file = file;
            this.name = name;
            this.expenseTypeId = expenseTypeId;
            this.paymentStatus = paymentStatus;
            this.transactionType = transactionType;
            this.amount = amount;
            this.description = description;
        }
    }

    public static class ValidationResult {
        public final boolean valid;
        public final String message;

        public ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }
    }
}
