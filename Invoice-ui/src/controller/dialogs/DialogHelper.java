package controller.dialogs;

import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Utility class to show dialogs using FXML
 */
public class DialogHelper {

    /**
     * Show Upload Invoice Dialog
     */
    public static Optional<UploadInvoiceDialogController.UploadResult> showUploadInvoiceDialog(
            List<?> costCenters, 
            List<?> expenseTypes,
            File preselectedFile) {
        
        try {
            FXMLLoader loader = new FXMLLoader(
                DialogHelper.class.getResource("/Pages/dialogs/UploadInvoiceDialog.fxml")
            );
            ScrollPane content = loader.load();  // Root is ScrollPane, not VBox
            UploadInvoiceDialogController controller = loader.getController();

            // Convert data to controller's inner classes
            List<UploadInvoiceDialogController.CostCenterItem> ccItems = costCenters.stream()
                    .map(cc -> {
                        if (cc instanceof CostCenterData) {
                            CostCenterData data = (CostCenterData) cc;
                            return new UploadInvoiceDialogController.CostCenterItem(data.getId(), data.getName());
                        }
                        return null;
                    })
                    .filter(item -> item != null)
                    .collect(Collectors.toList());

            List<UploadInvoiceDialogController.ExpenseTypeItem> etItems = expenseTypes.stream()
                    .map(et -> {
                        if (et instanceof ExpenseTypeData) {
                            ExpenseTypeData data = (ExpenseTypeData) et;
                            return new UploadInvoiceDialogController.ExpenseTypeItem(
                                data.getId(), data.getName(), data.getCostCenterName()
                            );
                        }
                        return null;
                    })
                    .filter(item -> item != null)
                    .collect(Collectors.toList());

            controller.setData(ccItems, etItems);
            
            if (preselectedFile != null) {
                controller.setFile(preselectedFile);
            }

            Dialog<UploadInvoiceDialogController.UploadResult> dialog = new Dialog<>();
            dialog.setTitle("Upload Invoice");
            dialog.setHeaderText("Upload a New Invoice");

            // content is already a ScrollPane, use directly
            content.setPrefHeight(500);
            content.setStyle("-fx-background-color: transparent;");

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(520);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF;");

            ButtonType uploadButton = new ButtonType("Upload", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(uploadButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(uploadButton).setStyle(
                "-fx-background-color: linear-gradient(to bottom, #10B981, #059669); " +
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; " +
                "-fx-padding: 10 24; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 8; -fx-padding: 10 24; -fx-cursor: hand;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == uploadButton) {
                    var validation = controller.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return controller.getResult();
                }
                return null;
            });

            return dialog.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Show Add/Edit Cost Center Dialog
     */
    public static Optional<CostCenterDialogController.CostCenterResult> showCostCenterDialog(
            Integer editId, String editName, String editDescription) {
        
        try {
            FXMLLoader loader = new FXMLLoader(
                DialogHelper.class.getResource("/Pages/dialogs/CostCenterDialog.fxml")
            );
            VBox content = loader.load();
            CostCenterDialogController controller = loader.getController();

            if (editId != null && editId > 0) {
                controller.setEditData(editId, editName, editDescription);
            }

            Dialog<CostCenterDialogController.CostCenterResult> dialog = new Dialog<>();
            dialog.setTitle(editId != null && editId > 0 ? "Edit Cost Center" : "Add Cost Center");
            dialog.setHeaderText(editId != null && editId > 0 ? "Update Cost Center" : "Create New Cost Center");

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(450);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF;");

            ButtonType saveButton = new ButtonType(
                editId != null && editId > 0 ? "Update" : "Add", 
                ButtonBar.ButtonData.OK_DONE
            );
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(saveButton).setStyle(
                "-fx-background-color: linear-gradient(to bottom, #2563EB, #1D4ED8); " +
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; " +
                "-fx-padding: 10 24; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 8; -fx-padding: 10 24; -fx-cursor: hand;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButton) {
                    var validation = controller.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return controller.getResult();
                }
                return null;
            });

            return dialog.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Show Add/Edit Expense Type Dialog
     */
    public static Optional<ExpenseTypeDialogController.ExpenseTypeResult> showExpenseTypeDialog(
            List<?> costCenters,
            Integer editId, String editName, String editDescription, String editCostCenterName) {
        
        try {
            FXMLLoader loader = new FXMLLoader(
                DialogHelper.class.getResource("/Pages/dialogs/ExpenseTypeDialog.fxml")
            );
            VBox content = loader.load();
            ExpenseTypeDialogController controller = loader.getController();

            // Convert cost centers
            List<ExpenseTypeDialogController.CostCenterItem> ccItems = costCenters.stream()
                    .map(cc -> {
                        if (cc instanceof CostCenterData) {
                            CostCenterData data = (CostCenterData) cc;
                            return new ExpenseTypeDialogController.CostCenterItem(data.getId(), data.getName());
                        }
                        return null;
                    })
                    .filter(item -> item != null)
                    .collect(Collectors.toList());

            controller.setCostCenters(ccItems);

            if (editId != null && editId > 0) {
                controller.setEditData(editId, editName, editDescription, editCostCenterName);
            }

            Dialog<ExpenseTypeDialogController.ExpenseTypeResult> dialog = new Dialog<>();
            dialog.setTitle(editId != null && editId > 0 ? "Edit Expense Type" : "Add Expense Type");
            dialog.setHeaderText(editId != null && editId > 0 ? "Update Expense Type" : "Create New Expense Type");

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().setPrefWidth(450);
            dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF;");

            ButtonType saveButton = new ButtonType(
                editId != null && editId > 0 ? "Update" : "Add", 
                ButtonBar.ButtonData.OK_DONE
            );
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            // Style buttons
            dialog.getDialogPane().lookupButton(saveButton).setStyle(
                "-fx-background-color: linear-gradient(to bottom, #2563EB, #1D4ED8); " +
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; " +
                "-fx-padding: 10 24; -fx-cursor: hand;"
            );
            dialog.getDialogPane().lookupButton(cancelButton).setStyle(
                "-fx-background-color: #F1F5F9; -fx-text-fill: #475569; " +
                "-fx-background-radius: 8; -fx-padding: 10 24; -fx-cursor: hand;"
            );

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButton) {
                    var validation = controller.validate();
                    if (!validation.valid) {
                        showError(validation.message);
                        return null;
                    }
                    return controller.getResult();
                }
                return null;
            });

            return dialog.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Error loading dialog: " + e.getMessage());
            return Optional.empty();
        }
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Data classes for compatibility
    public interface CostCenterData {
        int getId();
        String getName();
    }

    public interface ExpenseTypeData {
        int getId();
        String getName();
        String getCostCenterName();
    }
}
