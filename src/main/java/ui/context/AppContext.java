package ui.context;

import dao.CustomerDAO;
import dao.InventoryDAO;
import dao.InvoiceDAO;
import dao.JobCardDAO;
import dao.TechnicianDAO;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.stage.Stage;
import ui.controller.MainLayoutController;

import java.util.prefs.Preferences;

/**
 * Shared application context holding DAO singletons, user session info,
 * theme configuration, and navigation callbacks across controllers.
 */
public class AppContext {
    private static final AppContext INSTANCE = new AppContext();

    private final CustomerDAO customerDAO;
    private final TechnicianDAO technicianDAO;
    private final InventoryDAO inventoryDAO;
    private final JobCardDAO jobCardDAO;
    private final InvoiceDAO invoiceDAO;

    private Stage primaryStage;
    private MainLayoutController mainLayoutController;
    private String currentUser = "Admin";

    private static final String PREF_DARK_MODE = "darkMode";

    // Restores last theme preference (defaults to false = LIGHT mode)
    private final BooleanProperty darkMode = new SimpleBooleanProperty(loadSavedDarkMode());

    private static boolean loadSavedDarkMode() {
        try {
            return Preferences.userNodeForPackage(AppContext.class).getBoolean(PREF_DARK_MODE, false);
        } catch (Exception e) {
            return false;
        }
    }

    private AppContext() {
        this.customerDAO = new CustomerDAO();
        this.technicianDAO = new TechnicianDAO();
        this.inventoryDAO = new InventoryDAO();
        this.jobCardDAO = new JobCardDAO(customerDAO, technicianDAO, inventoryDAO);
        this.invoiceDAO = new InvoiceDAO(jobCardDAO);
    }

    public static AppContext getInstance() {
        return INSTANCE;
    }

    public CustomerDAO getCustomerDAO() { return customerDAO; }
    public TechnicianDAO getTechnicianDAO() { return technicianDAO; }
    public InventoryDAO getInventoryDAO() { return inventoryDAO; }
    public JobCardDAO getJobCardDAO() { return jobCardDAO; }
    public InvoiceDAO getInvoiceDAO() { return invoiceDAO; }

    public Stage getPrimaryStage() { return primaryStage; }
    public void setPrimaryStage(Stage primaryStage) { this.primaryStage = primaryStage; }

    public MainLayoutController getMainLayoutController() { return mainLayoutController; }
    public void setMainLayoutController(MainLayoutController mainLayoutController) {
        this.mainLayoutController = mainLayoutController;
    }

    public String getCurrentUser() { return currentUser; }
    public void setCurrentUser(String currentUser) { this.currentUser = currentUser; }

    public BooleanProperty darkModeProperty() { return darkMode; }
    public boolean isDarkMode() { return darkMode.get(); }
    public void setDarkMode(boolean dark) {
        this.darkMode.set(dark);
        try {
            Preferences.userNodeForPackage(AppContext.class).putBoolean(PREF_DARK_MODE, dark);
        } catch (Exception ignored) {}
    }
}
