package controller.dialogs;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller for Cost Center Dialog (Add/Edit)
 */
public class CostCenterDialogController implements Initializable {

    @FXML private TextField nameField;
    @FXML private TextArea descriptionArea;
    @FXML private BorderPane test;
    private int editingId = -1; // -1 means new, otherwise editing

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // No special initialization needed
    }

    /**
     * Set data for editing an existing cost center
     */
    public void setEditData(int id, String name, String description) {
        this.editingId = id;
        nameField.setText(name);
        descriptionArea.setText(description != null ? description : "");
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
            return new ValidationResult(false, "Please enter a cost center name.");
        }
        return new ValidationResult(true, null);
    }

    /**
     * Get the result data
     */
    public CostCenterResult getResult() {
        return new CostCenterResult(
                editingId,
                nameField.getText().trim(),
                descriptionArea.getText().trim()
        );
    }

    // Inner classes
    public static class CostCenterResult {
        public final int id;
        public final String name;
        public final String description;

        public CostCenterResult(int id, String name, String description) {
            this.id = id;
            this.name = name;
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
