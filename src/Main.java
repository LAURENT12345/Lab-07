/** Entry point: prepares the data and starts the login menu. */
public class Main {
    public static void main(String[] args) {
        IOInterface io = IOInterface.getInstance();
        try {
            AdminOperation.getInstance().registerAdmin();
            ProductOperation.getInstance().extractProductsFromFiles();
            io.printMessage("Welcome to the Clothing Shop. Run this program from the project folder (the one that contains data/).");
            io.mainMenu();
        } catch (IOInterface.InputClosedException e) {
            io.printMessage("\nInput closed. Goodbye!");
        } catch (RuntimeException e) {
            io.printErrorMessage("Main", "Unexpected problem: " + e.getMessage());
        }
    }
}
