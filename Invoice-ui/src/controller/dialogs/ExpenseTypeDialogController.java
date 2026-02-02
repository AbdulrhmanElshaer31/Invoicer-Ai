package controller.dialogs;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.collections.FXCollections;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for Expense Type Dialog (Add/Edit)
 */
public class ExpenseTypeDialogController implements Initializable {

    @FXML private TextField nameField;
    @FXML private ComboBox<CostCenterItem> costCenterCombo;
    @FXML private TextArea descriptionArea;

    private int editingId = -1; // -1 means new, otherwise editing
    private List<CostCenterItem> allCostCenters;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCostCenterCombo();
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

    /**
     * Set available cost centers
     */
    public void setCostCenters(List<CostCenterItem> costCenters) {
        this.allCostCenters = costCenters;
        costCenterCombo.setItems(FXCollections.observableArrayList(costCenters));
    }

    /**
     * Set data for editing an existing expense type
     */
    public void setEditData(int id, String name, String description, String costCenterName) {
        this.editingId = id;
        nameField.setText(name);
        descriptionArea.setText(description != null ? description : "");
        
        // Select the matching cost center
        if (costCenterName != null && allCostCenters != null) {
            for (CostCenterItem cc : allCostCenters) {
                if (cc.getName().equalsIgnoreCase(costCenterName)) {
                    costCenterCombo.setValue(cc);
                    break;
                }
            }
        }
    }

    /**
     * Check if we're editing or creating new
     */
    public boolean isEditing() {
        return editingId > 0;
    }

    /**
     * Get the ID being edited
     */
    public int getEditingId() {
        return editingId;
    }

    /**
     * Validate the form
     */
    public ValidationResult validate() {
        if (nameField.getText().trim().isEmpty()) {
            return new ValidationResult(false, "Please enter an expense type name.");
        }
        if (costCenterCombo.getValue() == null) {
            return new ValidationResult(false, "Please select a cost center.");
        }
        return new ValidationResult(true, null);
    }

    /**
     * Get the result data
     */
    public ExpenseTypeResult getResult() {
        return new ExpenseTypeResult(
                editingId,
                nameField.getText().trim(),
                costCenterCombo.getValue().getId(),
                descriptionArea.getText().trim()
        );
    }

    // Inner classes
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

    public static class ExpenseTypeResult {
        public final int id;
        public final String name;
        public final int costCenterId;
        public final String description;

        public ExpenseTypeResult(int id, String name, int costCenterId, String description) {
            this.id = id;
            this.name = name;
            this.costCenterId = costCenterId;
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
