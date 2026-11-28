package ui.controller;

import business.JobCard;
import dao.CustomerDAO;
import dao.InventoryDAO;
import dao.JobCardDAO;
import dao.TechnicianDAO;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.Customer;
import model.Part;
import model.Technician;
import ui.FixTrackApp;
import ui.context.AppContext;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class JobCardsController {

    @FXML private SplitPane splitPane;
    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cmbStatusFilter;
    @FXML private TableView<JobCard> tblJobCards;

    @FXML private TableColumn<JobCard, Integer> colJobId;
    @FXML private TableColumn<JobCard, String> colCustomer;
    @FXML private TableColumn<JobCard, String> colDevice;
    @FXML private TableColumn<JobCard, String> colSerial;
    @FXML private TableColumn<JobCard, String> colTech;
    @FXML private TableColumn<JobCard, String> colStatus;
    @FXML private TableColumn<JobCard, Double> colGrandTotal;
    @FXML private TableColumn<JobCard, String> colDate;

    @FXML private VBox drawerEmptyState;
    @FXML private VBox drawerContentState;
    @FXML private Label lblDrawerJobTitle;
    @FXML private Label lblDrawerStatusBadge;
    @FXML private Label lblDrawerCustomer;
    @FXML private Label lblDrawerDevice;
    @FXML private Label lblDrawerSerial;
    @FXML private Label lblDrawerTech;
    @FXML private Label lblDrawerComplaint;
    @FXML private Label lblDrawerDiagnosis;
    @FXML private Label lblDrawerLabor;
    @FXML private Label lblDrawerParts;
    @FXML private Label lblDrawerTotal;

    @FXML private Button btnAdvanceStatus;
    @FXML private Button btnAssignTech;
    @FXML private Button btnUpdateDiagnosis;
    @FXML private Button btnAddParts;
    @FXML private Button btnGenerateInvoice;

    private final ObservableList<JobCard> jobList = FXCollections.observableArrayList();
    private FilteredList<JobCard> filteredJobs;

    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadJobCards();

        // SplitPane: detail panel keeps its width on window resize; table gets extra space
        if (splitPane != null && splitPane.getItems().size() >= 2) {
            SplitPane.setResizableWithParent(splitPane.getItems().get(1), false);
        }

        tblJobCards.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) ->
                displayJobDetails(selected));
    }

    private void setupTable() {
        colJobId.setPrefWidth(70);       colJobId.setMinWidth(60);
        colCustomer.setPrefWidth(185);   colCustomer.setMinWidth(130);
        colDevice.setPrefWidth(185);     colDevice.setMinWidth(130);
        colSerial.setPrefWidth(155);     colSerial.setMinWidth(120);
        colTech.setPrefWidth(165);       colTech.setMinWidth(120);
        colStatus.setPrefWidth(155);     colStatus.setMinWidth(140);
        colGrandTotal.setPrefWidth(105); colGrandTotal.setMinWidth(85);
        colDate.setPrefWidth(170);       colDate.setMinWidth(145);

        colJobId.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getJobId()).asObject());
        colCustomer.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getCustomer() != null ? data.getValue().getCustomer().getName() : "Unknown"));
        colDevice.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDeviceDetails()));
        colSerial.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getSerialNo()));
        colTech.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getAssignedTech() != null ? data.getValue().getAssignedTech().getName() : "Unassigned"));
        colStatus.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus().name()));
        colGrandTotal.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().calculateTotal()).asObject());
        colDate.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDateCreated()));

        colStatus.setCellFactory(col -> new TableCell<JobCard, String>() {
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
                        case "INTAKE": badge.getStyleClass().add("badge-intake"); break;
                        case "DIAGNOSIS": badge.getStyleClass().add("badge-diagnosis"); break;
                        case "AWAITING_APPROVAL": badge.getStyleClass().add("badge-awaiting"); break;
                        case "REPAIRING": badge.getStyleClass().add("badge-repairing"); break;
                        case "QUALITY_CHECK": badge.getStyleClass().add("badge-quality"); break;
                        case "READY": badge.getStyleClass().add("badge-ready"); break;
                        case "COMPLETED": badge.getStyleClass().add("badge-completed"); break;
                        case "CANCELLED": badge.getStyleClass().add("badge-cancelled"); break;
                        default: badge.getStyleClass().add("badge-intake"); break;
                    }
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        colGrandTotal.setCellFactory(col -> new TableCell<JobCard, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("$%.2f", item));
            }
        });
    }

    private void setupFilters() {
        cmbStatusFilter.getItems().addAll("ALL", "INTAKE", "DIAGNOSIS", "AWAITING_APPROVAL",
                "REPAIRING", "QUALITY_CHECK", "READY", "COMPLETED", "CANCELLED");
        cmbStatusFilter.setValue("ALL");

        filteredJobs = new FilteredList<>(jobList, p -> true);

        Runnable applyFilter = () -> {
            String search = txtSearch.getText() == null ? "" : txtSearch.getText().toLowerCase().trim();
            String status = cmbStatusFilter.getValue();

            filteredJobs.setPredicate(job -> {
                boolean matchesStatus = "ALL".equalsIgnoreCase(status) || job.getStatus().name().equalsIgnoreCase(status);
                if (!matchesStatus) return false;

                if (search.isEmpty()) return true;

                String idStr = String.valueOf(job.getJobId());
                String cust = job.getCustomer() != null ? job.getCustomer().getName().toLowerCase() : "";
                String dev = job.getDeviceDetails() != null ? job.getDeviceDetails().toLowerCase() : "";
                String sn = job.getSerialNo() != null ? job.getSerialNo().toLowerCase() : "";

                return idStr.contains(search) || cust.contains(search) || dev.contains(search) || sn.contains(search);
            });
        };

        txtSearch.textProperty().addListener((obs, o, n) -> applyFilter.run());
        cmbStatusFilter.valueProperty().addListener((obs, o, n) -> applyFilter.run());

        tblJobCards.setItems(filteredJobs);
    }

    public void loadJobCards() {
        CompletableFuture.supplyAsync(() -> AppContext.getInstance().getJobCardDAO().getAllJobCards())
                .thenAccept(list -> Platform.runLater(() -> {
                    jobList.setAll(list);
                    if (!jobList.isEmpty()) {
                        tblJobCards.getSelectionModel().selectFirst();
                    } else {
                        displayJobDetails(null);
                    }
                }));
    }

    private void displayJobDetails(JobCard jc) {
        if (jc == null) {
            if (drawerEmptyState != null) drawerEmptyState.setVisible(true);
            if (drawerContentState != null) drawerContentState.setVisible(false);
            return;
        }

        if (drawerEmptyState != null) drawerEmptyState.setVisible(false);
        if (drawerContentState != null) drawerContentState.setVisible(true);

        lblDrawerJobTitle.setText("Job #" + jc.getJobId());
        lblDrawerStatusBadge.setText(jc.getStatus().name().replace("_", " "));
        lblDrawerStatusBadge.getStyleClass().clear();
        lblDrawerStatusBadge.getStyleClass().add("badge");
        switch (jc.getStatus()) {
            case INTAKE: lblDrawerStatusBadge.getStyleClass().add("badge-intake"); break;
            case DIAGNOSIS: lblDrawerStatusBadge.getStyleClass().add("badge-diagnosis"); break;
            case AWAITING_APPROVAL: lblDrawerStatusBadge.getStyleClass().add("badge-awaiting"); break;
            case REPAIRING: lblDrawerStatusBadge.getStyleClass().add("badge-repairing"); break;
            case QUALITY_CHECK: lblDrawerStatusBadge.getStyleClass().add("badge-quality"); break;
            case READY: lblDrawerStatusBadge.getStyleClass().add("badge-ready"); break;
            case COMPLETED: lblDrawerStatusBadge.getStyleClass().add("badge-completed"); break;
            case CANCELLED: lblDrawerStatusBadge.getStyleClass().add("badge-cancelled"); break;
        }

        lblDrawerCustomer.setText(jc.getCustomer() != null ? jc.getCustomer().getName() + " (" + jc.getCustomer().getPhone() + ")" : "-");
        lblDrawerDevice.setText(jc.getDeviceDetails());
        lblDrawerSerial.setText(jc.getSerialNo());
        lblDrawerTech.setText(jc.getAssignedTech() != null ? jc.getAssignedTech().getName() : "Unassigned");
        lblDrawerComplaint.setText(jc.getComplaint() == null || jc.getComplaint().isBlank() ? "None recorded" : jc.getComplaint());
        lblDrawerDiagnosis.setText(jc.getDiagnosis() == null || jc.getDiagnosis().isBlank() ? "Pending" : jc.getDiagnosis());
        lblDrawerLabor.setText(String.format("$%.2f", jc.getLaborCharge()));
        lblDrawerParts.setText(String.format("$%.2f", jc.getPartsTotal()));
        lblDrawerTotal.setText(String.format("$%.2f", jc.calculateTotal()));

        btnAdvanceStatus.setDisable(jc.getStatus() == JobCard.RepairStatus.COMPLETED || jc.getStatus() == JobCard.RepairStatus.CANCELLED);
        if (btnGenerateInvoice != null) {
            btnGenerateInvoice.setDisable(jc.getStatus() != JobCard.RepairStatus.READY && jc.getStatus() != JobCard.RepairStatus.COMPLETED);
        }
    }

    @FXML
    private void handleNewJobCard() {
        CustomerDAO customerDAO = AppContext.getInstance().getCustomerDAO();
        TechnicianDAO techDAO = AppContext.getInstance().getTechnicianDAO();

        List<Customer> customers = customerDAO.getAllCustomers();
        List<Technician> techs = techDAO.getAllTechnicians();

        if (customers.isEmpty()) {
            Alert warn = new Alert(Alert.AlertType.WARNING, "Register a customer before creating a job card.", ButtonType.OK);
            FixTrackApp.styleDialog(warn);
            warn.showAndWait();
            return;
        }

        Dialog<JobCard> dialog = new Dialog<>();
        dialog.setTitle("New Job Card");
        dialog.setHeaderText("Intake Device Details");

        DialogPane dialogPane = dialog.getDialogPane();
        ButtonType createBtnType = new ButtonType("Create Job Card", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(createBtnType, ButtonType.CANCEL);
        FixTrackApp.styleDialog(dialog);

        VBox content = new VBox(14);
        content.setPrefWidth(460);
        content.setPadding(new Insets(4, 0, 4, 0));

        VBox card = new VBox(12);
        card.getStyleClass().add("bento-card");

        Label lblCust = new Label("CUSTOMER");
        lblCust.getStyleClass().add("bento-label");
        ComboBox<Customer> cmbCustomer = new ComboBox<>(FXCollections.observableArrayList(customers));
        cmbCustomer.setMaxWidth(Double.MAX_VALUE);
        cmbCustomer.setConverter(new StringConverter<Customer>() {
            @Override public String toString(Customer c) { return c != null ? c.getName() + " (" + c.getPhone() + ")" : ""; }
            @Override public Customer fromString(String string) { return null; }
        });
        cmbCustomer.getSelectionModel().selectFirst();

        VBox devBox = new VBox(6);
        HBox.setHgrow(devBox, Priority.ALWAYS);
        Label lblDev = new Label("DEVICE MODEL");
        lblDev.getStyleClass().add("bento-label");
        TextField txtDevice = new TextField();
        txtDevice.setPromptText("e.g. MacBook Pro 14\"");
        devBox.getChildren().addAll(lblDev, txtDevice);

        VBox snBox = new VBox(6);
        HBox.setHgrow(snBox, Priority.ALWAYS);
        Label lblSn = new Label("SERIAL NUMBER");
        lblSn.getStyleClass().add("bento-label");
        TextField txtSerial = new TextField();
        txtSerial.setPromptText("Serial number");
        snBox.getChildren().addAll(lblSn, txtSerial);

        HBox deviceRow = new HBox(12, devBox, snBox);

        Label lblComp = new Label("REPORTED FAULT / COMPLAINT");
        lblComp.getStyleClass().add("bento-label");
        TextArea txtComplaint = new TextArea();
        txtComplaint.setPromptText("Describe the issue reported by the customer...");
        txtComplaint.setPrefRowCount(3);
        txtComplaint.setWrapText(true);

        Label lblTech = new Label("ASSIGN TECHNICIAN (OPTIONAL)");
        lblTech.getStyleClass().add("bento-label");
        ComboBox<Technician> cmbTech = new ComboBox<>(FXCollections.observableArrayList(techs));
        cmbTech.setMaxWidth(Double.MAX_VALUE);
        cmbTech.setPromptText("Select technician");
        cmbTech.setConverter(new StringConverter<Technician>() {
            @Override public String toString(Technician t) { return t != null ? t.getName() + " (" + t.getSpecialty() + ")" : "Unassigned"; }
            @Override public Technician fromString(String string) { return null; }
        });

        card.getChildren().addAll(lblCust, cmbCustomer, deviceRow, lblComp, txtComplaint, lblTech, cmbTech);
        content.getChildren().add(card);
        dialogPane.setContent(content);

        dialog.setResultConverter(btn -> {
            if (btn == createBtnType) {
                Customer cust = cmbCustomer.getValue();
                String dev = txtDevice.getText() == null ? "" : txtDevice.getText().trim();
                String sn = txtSerial.getText() == null ? "" : txtSerial.getText().trim();
                String comp = txtComplaint.getText() == null ? "" : txtComplaint.getText().trim();

                if (cust != null && !dev.isEmpty()) {
                    JobCard jc = new JobCard(0, cust, dev, sn, comp);
                    Technician assigned = cmbTech.getValue();
                    if (assigned != null) {
                        jc.assignTechnician(assigned);
                    }
                    return jc;
                }
            }
            return null;
        });

        Optional<JobCard> result = dialog.showAndWait();
        result.ifPresent(jc -> {
            AppContext.getInstance().getJobCardDAO().addJobCard(jc);
            loadJobCards();
        });
    }

    @FXML
    private void handleAdvanceStatus() {
        JobCard selected = tblJobCards.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        ChoiceDialog<JobCard.RepairStatus> dialog = new ChoiceDialog<>(
                getNextSuggestedStatus(selected.getStatus()),
                JobCard.RepairStatus.values()
        );
        dialog.setTitle("Update Status");
        dialog.setHeaderText("Advance Job #" + selected.getJobId());
        dialog.setContentText("Select new state:");
        FixTrackApp.styleDialog(dialog);

        Optional<JobCard.RepairStatus> result = dialog.showAndWait();
        result.ifPresent(newStatus -> {
            selected.updateStatus(newStatus);
            AppContext.getInstance().getJobCardDAO().updateJobCard(selected);
            tblJobCards.refresh();
            displayJobDetails(selected);
        });
    }

    private JobCard.RepairStatus getNextSuggestedStatus(JobCard.RepairStatus current) {
        switch (current) {
            case INTAKE: return JobCard.RepairStatus.DIAGNOSIS;
            case DIAGNOSIS: return JobCard.RepairStatus.AWAITING_APPROVAL;
            case AWAITING_APPROVAL: return JobCard.RepairStatus.REPAIRING;
            case REPAIRING: return JobCard.RepairStatus.QUALITY_CHECK;
            case QUALITY_CHECK: return JobCard.RepairStatus.READY;
            case READY: return JobCard.RepairStatus.COMPLETED;
            default: return current;
        }
    }

    @FXML
    private void handleAssignTech() {
        JobCard selected = tblJobCards.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        List<Technician> techs = AppContext.getInstance().getTechnicianDAO().getAllTechnicians();
        if (techs.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, "No technicians registered.", ButtonType.OK);
            FixTrackApp.styleDialog(info);
            info.showAndWait();
            return;
        }

        // Use a styled Dialog with ComboBox + StringConverter so we show "Name (Specialty)"
        // instead of the raw Technician.toString() that ChoiceDialog produces.
        Dialog<Technician> dialog = new Dialog<>();
        dialog.setTitle("Assign Technician");
        dialog.setHeaderText("Assign specialist to Job #" + selected.getJobId());
        DialogPane pane = dialog.getDialogPane();
        ButtonType assignBtn = new ButtonType("Assign", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(assignBtn, ButtonType.CANCEL);
        FixTrackApp.styleDialog(dialog);

        VBox content = new VBox(10);
        content.setPrefWidth(400);
        content.setPadding(new Insets(4, 0, 4, 0));

        VBox card = new VBox(8);
        card.getStyleClass().add("bento-card");

        Label lbl = new Label("TECHNICIAN");
        lbl.getStyleClass().add("bento-label");

        ComboBox<Technician> cmbTech = new ComboBox<>(FXCollections.observableArrayList(techs));
        cmbTech.setMaxWidth(Double.MAX_VALUE);
        cmbTech.setConverter(new StringConverter<Technician>() {
            @Override public String toString(Technician t) {
                return t != null ? t.getName() + " (" + t.getSpecialty() + ")" : "";
            }
            @Override public Technician fromString(String s) { return null; }
        });
        // Pre-select current technician if already assigned, otherwise first
        if (selected.getAssignedTech() != null) {
            techs.stream()
                 .filter(t -> t.getTechId() == selected.getAssignedTech().getTechId())
                 .findFirst()
                 .ifPresentOrElse(cmbTech.getSelectionModel()::select,
                                  () -> cmbTech.getSelectionModel().selectFirst());
        } else {
            cmbTech.getSelectionModel().selectFirst();
        }

        card.getChildren().addAll(lbl, cmbTech);
        content.getChildren().add(card);
        pane.setContent(content);

        dialog.setResultConverter(btn -> btn == assignBtn ? cmbTech.getValue() : null);

        Optional<Technician> result = dialog.showAndWait();
        result.ifPresent(tech -> {
            selected.assignTechnician(tech);
            AppContext.getInstance().getJobCardDAO().updateJobCard(selected);
            tblJobCards.refresh();
            displayJobDetails(selected);
        });
    }

    @FXML
    private void handleUpdateDiagnosis() {
        JobCard selected = tblJobCards.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Diagnosis & Labor");
        dialog.setHeaderText("Job #" + selected.getJobId() + " – " + selected.getDeviceDetails());

        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        FixTrackApp.styleDialog(dialog);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);

        TextArea txtDiag = new TextArea(selected.getDiagnosis());
        txtDiag.setPrefRowCount(3);
        TextField txtLabor = new TextField(String.format("%.2f", selected.getLaborCharge()));

        grid.add(new Label("Diagnosis Notes:"), 0, 0);
        grid.add(txtDiag, 1, 0);
        grid.add(new Label("Labor Charge ($):"), 0, 1);
        grid.add(txtLabor, 1, 1);

        pane.setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            selected.setDiagnosis(txtDiag.getText());
            try {
                double labor = Double.parseDouble(txtLabor.getText().trim());
                selected.setLaborCharge(labor);
            } catch (NumberFormatException ignored) {}

            AppContext.getInstance().getJobCardDAO().updateJobCard(selected);
            tblJobCards.refresh();
            displayJobDetails(selected);
        }
    }

    @FXML
    private void handleAddParts() {
        JobCard selected = tblJobCards.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        InventoryDAO inventoryDAO = AppContext.getInstance().getInventoryDAO();
        List<Part> parts = inventoryDAO.getAllParts();
        if (parts.isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, "No parts in inventory catalogue.", ButtonType.OK);
            FixTrackApp.styleDialog(info);
            info.showAndWait();
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Consume Inventory Part");
        dialog.setHeaderText("Add Part to Job #" + selected.getJobId());

        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        FixTrackApp.styleDialog(dialog);
        FixTrackApp.styleDialog(dialog);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);

        ComboBox<Part> cmbPart = new ComboBox<>(FXCollections.observableArrayList(parts));
        cmbPart.setConverter(new StringConverter<Part>() {
            @Override public String toString(Part p) {
                return p != null ? p.getPartName() + " (" + p.getStockQuantity() + " left, $" + p.getPrice() + ")" : "";
            }
            @Override public Part fromString(String string) { return null; }
        });
        cmbPart.getSelectionModel().selectFirst();

        Spinner<Integer> spnQty = new Spinner<>(1, 100, 1);

        grid.add(new Label("Part:"), 0, 0);
        grid.add(cmbPart, 1, 0);
        grid.add(new Label("Quantity:"), 0, 1);
        grid.add(spnQty, 1, 1);

        pane.setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            Part part = cmbPart.getValue();
            int qty = spnQty.getValue();
            if (part != null) {
                boolean success = selected.addPart(part, qty);
                if (success) {
                    AppContext.getInstance().getJobCardDAO().saveJobParts(selected);
                    inventoryDAO.updatePart(part);
                    tblJobCards.refresh();
                    displayJobDetails(selected);
                } else {
                    Alert err = new Alert(Alert.AlertType.ERROR, "Insufficient stock for " + part.getPartName(), ButtonType.OK);
                    FixTrackApp.styleDialog(err);
                    err.showAndWait();
                }
            }
        }
    }

    @FXML
    private void handleGenerateInvoiceForJob() {
        JobCard selected = tblJobCards.getSelectionModel().getSelectedItem();
        if (selected != null) {
            AppContext.getInstance().getMainLayoutController().navigateTo("Invoices");
        }
    }

    @FXML
    private void handleRefresh() {
        loadJobCards();
    }
}
