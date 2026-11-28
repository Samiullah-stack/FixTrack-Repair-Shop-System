package ui.controller;

import business.Invoice;
import business.JobCard;
import dao.InvoiceDAO;
import dao.JobCardDAO;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import ui.FixTrackApp;
import ui.context.AppContext;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class InvoicesController {

    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbPaymentFilter;
    @FXML private TableView<Invoice> tblInvoices;

    @FXML private TableColumn<Invoice, Integer> colInvoiceId;
    @FXML private TableColumn<Invoice, Integer> colJobId;
    @FXML private TableColumn<Invoice, String> colCustomer;
    @FXML private TableColumn<Invoice, String> colDevice;
    @FXML private TableColumn<Invoice, Double> colPartsTotal;
    @FXML private TableColumn<Invoice, Double> colLabor;
    @FXML private TableColumn<Invoice, Double> colDiscount;
    @FXML private TableColumn<Invoice, Double> colGrandTotal;
    @FXML private TableColumn<Invoice, String> colPaymentStatus;

    @FXML private Button btnProcessPayment;
    @FXML private Button btnViewReceipt;

    private final ObservableList<Invoice> invoiceList = FXCollections.observableArrayList();
    private FilteredList<Invoice> filteredInvoices;

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadInvoices();

        tblInvoices.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> {
            boolean hasSelection = (selected != null);
            btnViewReceipt.setDisable(!hasSelection);
            btnProcessPayment.setDisable(!hasSelection || selected.getPaymentStatus() != Invoice.PaymentStatus.PENDING);
        });
    }

    private void setupTable() {
        colInvoiceId.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getInvoiceId()).asObject());
        colJobId.setCellValueFactory(data -> new SimpleIntegerProperty(
                data.getValue().getJobCard() != null ? data.getValue().getJobCard().getJobId() : 0).asObject());
        colCustomer.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getJobCard() != null && data.getValue().getJobCard().getCustomer() != null ?
                        data.getValue().getJobCard().getCustomer().getName() : "Unknown"));
        colDevice.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getJobCard() != null ? data.getValue().getJobCard().getDeviceDetails() : "-"));
        colPartsTotal.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getPartsTotal()).asObject());
        colLabor.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getLaborCharge()).asObject());
        colDiscount.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getDiscount()).asObject());
        colGrandTotal.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getGrandTotal()).asObject());
        colPaymentStatus.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPaymentStatus().name()));

        colPartsTotal.setCellFactory(col -> formatCurrencyCell());
        colLabor.setCellFactory(col -> formatCurrencyCell());
        colDiscount.setCellFactory(col -> formatCurrencyCell());
        colGrandTotal.setCellFactory(col -> formatCurrencyCell());

        colPaymentStatus.setCellFactory(col -> new TableCell<Invoice, String>() {
            private final Label badge = new Label();
            {
                badge.getStyleClass().add("badge");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    badge.setText(item.replace("_", " "));
                    badge.getStyleClass().removeIf(c -> c.startsWith("badge-"));
                    switch (item) {
                        case "PENDING":
                            badge.getStyleClass().add("badge-pending");
                            break;
                        case "PAID_CASH":
                            badge.getStyleClass().add("badge-paid");
                            break;
                        case "PAID_CARD":
                            badge.getStyleClass().add("badge-repairing");
                            break;
                        default:
                            badge.getStyleClass().add("badge-intake");
                            break;
                    }
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
    }

    private TableCell<Invoice, Double> formatCurrencyCell() {
        return new TableCell<Invoice, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("$%.2f", item));
            }
        };
    }

    private void setupFilters() {
        cmbPaymentFilter.getItems().addAll("ALL", "PENDING", "PAID_CASH", "PAID_CARD");
        cmbPaymentFilter.setValue("ALL");

        filteredInvoices = new FilteredList<>(invoiceList, p -> true);

        Runnable applyFilter = () -> {
            String query = txtSearch.getText() == null ? "" : txtSearch.getText().toLowerCase().trim();
            String status = cmbPaymentFilter.getValue();

            filteredInvoices.setPredicate(inv -> {
                boolean matchStatus = "ALL".equalsIgnoreCase(status) || inv.getPaymentStatus().name().equalsIgnoreCase(status);
                if (!matchStatus) return false;

                if (query.isEmpty()) return true;

                String invId = String.valueOf(inv.getInvoiceId());
                String jobId = (inv.getJobCard() != null) ? String.valueOf(inv.getJobCard().getJobId()) : "";
                String cust = (inv.getJobCard() != null && inv.getJobCard().getCustomer() != null) ?
                        inv.getJobCard().getCustomer().getName().toLowerCase() : "";
                String dev = (inv.getJobCard() != null) ? inv.getJobCard().getDeviceDetails().toLowerCase() : "";

                return invId.contains(query) || jobId.contains(query) || cust.contains(query) || dev.contains(query);
            });
        };

        txtSearch.textProperty().addListener((obs, o, n) -> applyFilter.run());
        cmbPaymentFilter.valueProperty().addListener((obs, o, n) -> applyFilter.run());

        tblInvoices.setItems(filteredInvoices);
    }

    public void loadInvoices() {
        CompletableFuture.supplyAsync(() -> AppContext.getInstance().getInvoiceDAO().getAllInvoices())
                .thenAccept(list -> Platform.runLater(() -> {
                    invoiceList.setAll(list);
                    if (!invoiceList.isEmpty()) {
                        tblInvoices.getSelectionModel().selectFirst();
                    } else {
                        btnProcessPayment.setDisable(true);
                        btnViewReceipt.setDisable(true);
                    }
                }));
    }

    @FXML
    private void handleGenerateInvoice() {
        JobCardDAO jobCardDAO = AppContext.getInstance().getJobCardDAO();
        InvoiceDAO invoiceDAO = AppContext.getInstance().getInvoiceDAO();

        List<JobCard> unbilledJobs = jobCardDAO.getAllJobCards().stream()
                .filter(j -> !invoiceDAO.existsForJob(j.getJobId()))
                .collect(Collectors.toList());

        if (unbilledJobs.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, "All existing job cards have invoices generated.", ButtonType.OK);
            FixTrackApp.styleDialog(info);
            info.showAndWait();
            return;
        }

        Dialog<Invoice> dialog = new Dialog<>();
        dialog.setTitle("Generate Invoice");
        dialog.setHeaderText("Invoice Billing Portal");

        DialogPane pane = dialog.getDialogPane();
        ButtonType generateBtnType = new ButtonType("Generate Invoice", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(generateBtnType, ButtonType.CANCEL);
        FixTrackApp.styleDialog(dialog);

        VBox rootBox = new VBox(16);
        rootBox.setPrefWidth(460);
        rootBox.setPadding(new Insets(4, 0, 4, 0));

        // 1. Job Card Selector
        VBox jobSelectBox = new VBox(6);
        Label lblSelectJob = new Label("SELECT COMPLETED / ACTIVE JOB CARD");
        lblSelectJob.getStyleClass().add("bento-label");

        ComboBox<JobCard> cmbJob = new ComboBox<>(FXCollections.observableArrayList(unbilledJobs));
        cmbJob.setMaxWidth(Double.MAX_VALUE);
        cmbJob.setConverter(new StringConverter<JobCard>() {
            @Override public String toString(JobCard j) {
                return j != null ? "Job #" + j.getJobId() + " — " + j.getCustomer().getName() + " (" + j.getDeviceDetails() + ")" : "";
            }
            @Override public JobCard fromString(String string) { return null; }
        });
        cmbJob.getSelectionModel().selectFirst();
        jobSelectBox.getChildren().addAll(lblSelectJob, cmbJob);

        // 2. Billing Breakdown Card
        VBox summaryCard = new VBox(10);
        summaryCard.getStyleClass().add("bento-card");

        Label lblBreakdownTitle = new Label("BILLING BREAKDOWN");
        lblBreakdownTitle.getStyleClass().add("bento-label");

        Label lblCustVal = new Label("-");
        lblCustVal.getStyleClass().add("user-name");
        Label lblDeviceVal = new Label("-");
        lblDeviceVal.getStyleClass().add("user-name");
        Label lblPartsVal = new Label("$0.00");
        lblPartsVal.getStyleClass().add("user-name");
        Label lblLaborVal = new Label("$0.00");
        lblLaborVal.getStyleClass().add("user-name");
        Label lblSubtotalVal = new Label("$0.00");
        lblSubtotalVal.getStyleClass().add("user-name");

        GridPane breakdownGrid = new GridPane();
        breakdownGrid.setHgap(12);
        breakdownGrid.setVgap(8);

        Label l1 = new Label("Customer"); l1.getStyleClass().add("bento-label");
        Label l2 = new Label("Device");   l2.getStyleClass().add("bento-label");
        Label l3 = new Label("Parts Total"); l3.getStyleClass().add("bento-label");
        Label l4 = new Label("Labor Charge"); l4.getStyleClass().add("bento-label");
        Label l5 = new Label("Subtotal"); l5.getStyleClass().add("bento-label");

        breakdownGrid.add(l1, 0, 0); breakdownGrid.add(lblCustVal, 1, 0);
        breakdownGrid.add(l2, 0, 1); breakdownGrid.add(lblDeviceVal, 1, 1);
        breakdownGrid.add(l3, 0, 2); breakdownGrid.add(lblPartsVal, 1, 2);
        breakdownGrid.add(l4, 0, 3); breakdownGrid.add(lblLaborVal, 1, 3);
        breakdownGrid.add(l5, 0, 4); breakdownGrid.add(lblSubtotalVal, 1, 4);

        summaryCard.getChildren().addAll(lblBreakdownTitle, new Separator(), breakdownGrid);

        // 3. Discount & Grand Total Row
        VBox discountBox = new VBox(6);
        Label lblDiscount = new Label("DISCOUNT ($)");
        lblDiscount.getStyleClass().add("bento-label");
        TextField txtDiscount = new TextField("0.00");
        txtDiscount.setPromptText("0.00");
        discountBox.getChildren().addAll(lblDiscount, txtDiscount);

        HBox totalBar = new HBox(12);
        totalBar.setAlignment(Pos.CENTER_LEFT);
        totalBar.getStyleClass().add("bento-card");
        Label lblTotalCaption = new Label("GRAND TOTAL");
        lblTotalCaption.getStyleClass().add("bento-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label lblGrandTotalPreview = new Label("$0.00");
        lblGrandTotalPreview.getStyleClass().add("bento-number");
        totalBar.getChildren().addAll(lblTotalCaption, spacer, lblGrandTotalPreview);

        Runnable updateTotals = () -> {
            JobCard jc = cmbJob.getValue();
            if (jc != null) {
                lblCustVal.setText(jc.getCustomer() != null ? jc.getCustomer().getName() : "Unknown");
                lblDeviceVal.setText(jc.getDeviceDetails());
                lblPartsVal.setText(String.format("$%.2f", jc.getPartsTotal()));
                lblLaborVal.setText(String.format("$%.2f", jc.getLaborCharge()));
                double subtotal = jc.getLaborCharge() + jc.getPartsTotal();
                lblSubtotalVal.setText(String.format("$%.2f", subtotal));
                try {
                    double disc = Math.max(0, Double.parseDouble(txtDiscount.getText().trim()));
                    double grand = Math.max(0, subtotal - disc);
                    lblGrandTotalPreview.setText(String.format("$%.2f", grand));
                } catch (NumberFormatException e) {
                    lblGrandTotalPreview.setText(String.format("$%.2f", subtotal));
                }
            }
        };

        cmbJob.valueProperty().addListener((obs, o, n) -> updateTotals.run());
        txtDiscount.textProperty().addListener((obs, o, n) -> updateTotals.run());
        updateTotals.run();

        rootBox.getChildren().addAll(jobSelectBox, summaryCard, discountBox, totalBar);
        pane.setContent(rootBox);

        dialog.setResultConverter(btn -> {
            if (btn == generateBtnType) {
                JobCard jc = cmbJob.getValue();
                double disc = 0.0;
                try {
                    disc = Math.max(0, Double.parseDouble(txtDiscount.getText().trim()));
                } catch (NumberFormatException ignored) {}

                if (jc != null) {
                    return new Invoice(0, jc, disc);
                }
            }
            return null;
        });

        Optional<Invoice> res = dialog.showAndWait();
        res.ifPresent(invoice -> {
            AppContext.getInstance().getInvoiceDAO().addInvoice(invoice);
            loadInvoices();
        });
    }

    @FXML
    private void handleProcessPayment() {
        Invoice selected = tblInvoices.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getPaymentStatus() != Invoice.PaymentStatus.PENDING) return;

        ChoiceDialog<String> dialog = new ChoiceDialog<>("Cash", "Cash", "Card");
        dialog.setTitle("Process Payment");
        dialog.setHeaderText("Invoice #" + selected.getInvoiceId() + "  •  $" + String.format("%.2f", selected.getGrandTotal()));
        dialog.setContentText("Payment Method:");
        FixTrackApp.styleDialog(dialog);

        Optional<String> res = dialog.showAndWait();
        res.ifPresent(method -> {
            Invoice.PaymentStatus status = "Cash".equals(method) ? Invoice.PaymentStatus.PAID_CASH : Invoice.PaymentStatus.PAID_CARD;
            boolean success = selected.processPayment(status);
            if (success) {
                AppContext.getInstance().getInvoiceDAO().updateInvoice(selected);
                AppContext.getInstance().getJobCardDAO().updateJobCard(selected.getJobCard());
                tblInvoices.refresh();
                btnProcessPayment.setDisable(true);
            }
        });
    }

    @FXML
    private void handleViewReceipt() {
        Invoice selected = tblInvoices.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Invoice Receipt");
        alert.setHeaderText("Invoice #" + selected.getInvoiceId());

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Invoice ID   : #%d%n", selected.getInvoiceId()));
        if (selected.getJobCard() != null) {
            sb.append(String.format("Job Card     : #%d%n", selected.getJobCard().getJobId()));
            if (selected.getJobCard().getCustomer() != null) {
                sb.append(String.format("Customer     : %s (%s)%n", selected.getJobCard().getCustomer().getName(), selected.getJobCard().getCustomer().getPhone()));
            }
            sb.append(String.format("Device       : %s%n", selected.getJobCard().getDeviceDetails()));
        }
        sb.append("──────────────────────────────────────────\n");
        sb.append(String.format("Parts Total  : $%.2f%n", selected.getPartsTotal()));
        sb.append(String.format("Labor Charge : $%.2f%n", selected.getLaborCharge()));
        sb.append(String.format("Discount     : -$%.2f%n", selected.getDiscount()));
        sb.append("──────────────────────────────────────────\n");
        sb.append(String.format("Grand Total  : $%.2f%n", selected.getGrandTotal()));
        sb.append(String.format("Status       : %s%n", selected.getPaymentStatus()));

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setPrefWidth(420);
        textArea.setPrefHeight(260);

        alert.getDialogPane().setContent(textArea);
        FixTrackApp.styleDialog(alert);
        alert.showAndWait();
    }

    @FXML
    private void handleRefresh() {
        loadInvoices();
    }
}
