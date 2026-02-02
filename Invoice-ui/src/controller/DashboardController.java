package controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.*;
import javafx.scene.control.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DashboardController - Handles dashboard statistics and charts
 * Manual refresh only (no auto-refresh)
 */
public class DashboardController implements Initializable {

    // ============== STAT LABELS ==============
    @FXML private Label totalInvoicesLabel;
    @FXML private Label generatedLabel;
    @FXML private Label uploadedLabel;
    @FXML private Label costCentersLabel;
    @FXML private Label expenseTypesLabel;
    @FXML private Label paidLabel;
    @FXML private Label unpaidLabel;
    @FXML private Label debitLabel;
    @FXML private Label creditLabel;

    // ============== CHARTS ==============
    @FXML private PieChart paymentStatusChart;
    @FXML private PieChart transactionTypeChart;
    @FXML private LineChart<String, Number> invoiceTrendsChart;

    // ============== REFRESH CONTROLS ==============
    @FXML private Label lastUpdatedLabel;
    @FXML private Button refreshBtn;

    // ============== STATE ==============
    private boolean isRefreshing = false;

    private static final String API_BASE = "http://localhost:8080/api";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        updateLastUpdatedLabel();
        loadDashboardStats();
    }

    // ============== MANUAL REFRESH ==============
    @FXML
    private void refreshDashboard() {
        if (isRefreshing) return; // Prevent multiple simultaneous refreshes

        // Show loading state
        if (refreshBtn != null) {
            refreshBtn.setDisable(true);
            refreshBtn.setText("Loading...");
        }

        loadDashboardStats();
    }

    private void updateLastUpdatedLabel() {
        if (lastUpdatedLabel != null) {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            lastUpdatedLabel.setText(time);
        }
    }

    // ============== LOAD DASHBOARD STATS ==============
    private void loadDashboardStats() {
        isRefreshing = true;

        new Thread(() -> {
            try {
                String invoicesJson = makeAuthenticatedGetRequest(API_BASE + "/invoices");
                String costCentersJson = makeAuthenticatedGetRequest(API_BASE + "/cost-centers");
                String expenseTypesJson = makeAuthenticatedGetRequest(API_BASE + "/expense-types");

                if (invoicesJson != null) {
                    int total = countArrayItems(invoicesJson);
                    int generated = countByField(invoicesJson, "invoiceType", "GENERATED");
                    int uploaded = countByField(invoicesJson, "invoiceType", "UPLOADED");
                    int paid = countByField(invoicesJson, "paymentStatus", "PAID");
                    int unpaid = countByField(invoicesJson, "paymentStatus", "UNPAID") + countByField(invoicesJson, "paymentStatus", "PENDING");
                    int debit = countByField(invoicesJson, "transactionType", "DEBIT");
                    int credit = countByField(invoicesJson, "transactionType", "CREDIT");
                    int costCentersCount = costCentersJson != null ? countArrayItems(costCentersJson) : 0;
                    int expenseTypesCount = expenseTypesJson != null ? countArrayItems(expenseTypesJson) : 0;

                    Platform.runLater(() -> {
                        // Update stat labels
                        if (totalInvoicesLabel != null) totalInvoicesLabel.setText(String.valueOf(total));
                        if (generatedLabel != null) generatedLabel.setText(String.valueOf(generated));
                        if (uploadedLabel != null) uploadedLabel.setText(String.valueOf(uploaded));
                        if (costCentersLabel != null) costCentersLabel.setText(String.valueOf(costCentersCount));
                        if (expenseTypesLabel != null) expenseTypesLabel.setText(String.valueOf(expenseTypesCount));
                        if (paidLabel != null) paidLabel.setText(String.valueOf(paid));
                        if (unpaidLabel != null) unpaidLabel.setText(String.valueOf(unpaid));
                        if (debitLabel != null) debitLabel.setText(String.valueOf(debit));
                        if (creditLabel != null) creditLabel.setText(String.valueOf(credit));

                        // Update charts
                        updatePaymentStatusChart(paid, unpaid);
                        updateTransactionTypeChart(debit, credit);
                        loadTrendsChart(invoicesJson);

                        // Update last refreshed time
                        updateLastUpdatedLabel();

                        // Reset refresh button state
                        if (refreshBtn != null) {
                            refreshBtn.setDisable(false);
                            refreshBtn.setText("↻ Refresh");
                        }

                        isRefreshing = false;
                    });
                } else {
                    Platform.runLater(() -> {
                        if (refreshBtn != null) {
                            refreshBtn.setDisable(false);
                            refreshBtn.setText("↻ Refresh");
                        }
                        isRefreshing = false;
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    if (refreshBtn != null) {
                        refreshBtn.setDisable(false);
                        refreshBtn.setText("↻ Refresh");
                    }
                    isRefreshing = false;
                });
            }
        }).start();
    }

    // ============== CHART UPDATE METHODS ==============
    private void updatePaymentStatusChart(int paid, int unpaid) {
        if (paymentStatusChart == null) return;
        paymentStatusChart.setData(FXCollections.observableArrayList(
            new PieChart.Data("PAID (" + paid + ")", Math.max(paid, 1)),
            new PieChart.Data("UNPAID (" + unpaid + ")", Math.max(unpaid, 1))
        ));
    }

    private void updateTransactionTypeChart(int debit, int credit) {
        if (transactionTypeChart == null) return;
        transactionTypeChart.setData(FXCollections.observableArrayList(
            new PieChart.Data("DEBIT (" + debit + ")", Math.max(debit, 1)),
            new PieChart.Data("CREDIT (" + credit + ")", Math.max(credit, 1))
        ));
    }

    private void loadTrendsChart(String invoicesJson) {
        if (invoiceTrendsChart == null) return;
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Invoices");

        // Parse actual invoice dates and group by month
        Map<String, Integer> monthCounts = new LinkedHashMap<>();
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

        // Initialize all months with 0
        for (String month : months) {
            monthCounts.put(month, 0);
        }

        // Count invoices by month from actual data
        if (invoicesJson != null) {
            Pattern datePattern = Pattern.compile("\"createdAt\":\"(\\d{4})-(\\d{2})-(\\d{2})");
            Matcher m = datePattern.matcher(invoicesJson);
            while (m.find()) {
                int monthIndex = Integer.parseInt(m.group(2)) - 1;
                if (monthIndex >= 0 && monthIndex < 12) {
                    String month = months[monthIndex];
                    monthCounts.put(month, monthCounts.get(month) + 1);
                }
            }
        }

        // Add data to series
        for (String month : months) {
            series.getData().add(new XYChart.Data<>(month, monthCounts.get(month)));
        }

        invoiceTrendsChart.getData().clear();
        invoiceTrendsChart.getData().add(series);
    }

    // ============== HELPER METHODS ==============
    private int countArrayItems(String json) {
        if (json == null || json.isEmpty()) return 0;
        int count = 0, depth = 0;
        for (char c : json.toCharArray()) {
            if (c == '{') { if (depth == 0) count++; depth++; }
            else if (c == '}') depth--;
        }
        return count;
    }

    private int countByField(String json, String field, String value) {
        int count = 0;
        String pattern = "\"" + field + "\":\"" + value + "\"";
        int index = 0;
        while ((index = json.indexOf(pattern, index)) != -1) { count++; index += pattern.length(); }
        return count;
    }

    private String makeAuthenticatedGetRequest(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Content-Type", "application/json");
            String token = SessionManager.getInstance().getToken();
            if (token != null && !token.isEmpty()) conn.setRequestProperty("Authorization", "Bearer " + token);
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
        } catch (Exception e) { e.printStackTrace(); }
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
}
