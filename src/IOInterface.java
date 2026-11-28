import java.util.List;
import java.util.Scanner;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/** All console input and output of the program, plus the menu flow of every role. */
public class IOInterface {
    private static final IOInterface INSTANCE = new IOInterface();

    private final Scanner scanner = new Scanner(System.in);
    private final UserOperation userOps = UserOperation.getInstance();
    private final CustomerOperation customerOps = CustomerOperation.getInstance();
    private final ProductOperation productOps = ProductOperation.getInstance();
    private final OrderOperation orderOps = OrderOperation.getInstance();
    private User currentUser;

    /** Thrown when standard input ends (for example Ctrl+D), so the program can stop cleanly. */
    public static class InputClosedException extends RuntimeException {
        public InputClosedException() {
            super("Input stream closed");
        }
    }

    private IOInterface() { }

    public static IOInterface getInstance() {
        return INSTANCE;
    }

    /**
     * Prints the prompt and reads one line. Arguments are separated by whitespace; extra
     * arguments are ignored and missing ones are returned as empty strings.
     */
    public String[] getUserInput(String message, int numOfArgs) {
        System.out.print(message);
        if (!scanner.hasNextLine()) {
            throw new InputClosedException();
        }
        String[] parts = scanner.nextLine().trim().split("\\s+");
        String[] result = new String[numOfArgs];
        for (int i = 0; i < numOfArgs; i++) {
            result[i] = i < parts.length ? parts[i] : "";
        }
        return result;
    }

    // ------------------------------------------------------------------ menus

    public void mainMenu() {
        while (true) {
            printMessage("\n===== MAIN MENU =====\n(1) Login\n(2) Register\n(3) Quit");
            String choice = getUserInput("Enter your choice (1-3): ", 1)[0];
            switch (choice) {
                case "1":
                    safely("Login", this::loginFlow);
                    break;
                case "2":
                    safely("Register", () -> registerFlow("Register"));
                    break;
                case "3":
                    printMessage("Goodbye!");
                    return;
                default:
                    printErrorMessage("Main menu", "Invalid choice '" + choice + "'. Please enter 1, 2 or 3.");
            }
        }
    }

    public void adminMenu() {
        while (true) {
            printMessage("\n===== ADMIN MENU (" + currentUser.getUserName() + ") =====\n"
                    + "(1) Show products\n(2) Add customers\n(3) Show customers\n(4) Show orders\n"
                    + "(5) Generate test data\n(6) Generate all statistical figures\n"
                    + "(7) Delete all data\n(8) Logout");
            String choice = getUserInput("Enter your choice (1-8): ", 1)[0];
            switch (choice) {
                case "1":
                    safely("Show products", () -> browse("admin", "Product",
                            p -> productOps.getProductList(p), id -> productOps.deleteProduct(id)));
                    break;
                case "2":
                    safely("Add customers", () -> registerFlow("Add customers"));
                    break;
                case "3":
                    safely("Show customers", () -> browse("admin", "Customer",
                            p -> customerOps.getCustomerList(p), id -> customerOps.deleteCustomer(id)));
                    break;
                case "4":
                    safely("Show orders", () -> browse("admin", "Order",
                            p -> orderOps.getOrderList(null, p), id -> orderOps.deleteOrder(id)));
                    break;
                case "5":
                    safely("Generate test data", () -> {
                        orderOps.generateTestOrderData();
                        printMessage("Test data generated: 10 test customers (password Test12345) with 50-200 orders each.");
                    });
                    break;
                case "6":
                    generateAllFigures();
                    break;
                case "7":
                    safely("Delete all data", this::deleteAllDataFlow);
                    break;
                case "8":
                    logout();
                    return;
                default:
                    printErrorMessage("Admin menu", "Invalid choice '" + choice + "'. Please enter a number from 1 to 8.");
            }
        }
    }

    public void customerMenu() {
        while (true) {
            printMessage("\n===== CUSTOMER MENU (" + currentUser.getUserName() + ") =====\n"
                    + "(1) Show profile\n(2) Update profile\n(3) Show products (\"3\" or \"3 keyword\")\n"
                    + "(4) Show history orders\n(5) Generate all consumption figures\n(6) Logout");
            String[] in = getUserInput("Enter your choice (1-6): ", 2);
            String choice = in[0];
            String keyword = in[1];
            switch (choice) {
                case "1":
                    printObject(currentUser);
                    break;
                case "2":
                    safely("Update profile", this::updateProfileFlow);
                    break;
                case "3":
                    safely("Show products", () -> showProductsFlow(keyword));
                    break;
                case "4":
                    safely("Show history orders", () -> browse("customer", "Order",
                            p -> orderOps.getOrderList(currentUser.getUserId(), p), null));
                    break;
                case "5":
                    safely("Consumption figure", () -> {
                        orderOps.generateSingleCustomerConsumptionFigure(currentUser.getUserId());
                        printMessage("Consumption figure saved to data/figure.");
                    });
                    break;
                case "6":
                    logout();
                    return;
                default:
                    printErrorMessage("Customer menu", "Invalid choice '" + choice + "'. Please enter a number from 1 to 6.");
            }
        }
    }

    // ------------------------------------------------------------------ flows

    private void loginFlow() {
        String[] in = getUserInput("Enter username and password separated by a space: ", 2);
        if (in[0].isEmpty() || in[1].isEmpty()) {
            printErrorMessage("Login", "Both a username and a password are required, e.g. alex_nguyen Pass123");
            return;
        }
        User user = userOps.login(in[0], in[1]);
        if (user == null) {
            printErrorMessage("Login", "Wrong username or password.");
            return;
        }
        currentUser = user;
        printMessage("Login successful. Welcome, " + user.getUserName() + "!");
        if ("admin".equals(user.getUserRole())) {
            adminMenu();
        } else {
            customerMenu();
        }
    }

    /** Shared by customer self-registration and "Add customers" of the admin. */
    private void registerFlow(String source) {
        String[] in = getUserInput("Enter username password email mobile separated by spaces: ", 4);
        String name = in[0];
        String password = in[1];
        String email = in[2];
        String mobile = in[3];
        if (name.isEmpty() || password.isEmpty() || email.isEmpty() || mobile.isEmpty()) {
            printErrorMessage(source, "All 4 values are required, e.g. john_smith Abc12345 john@mail.com 0412345678");
        } else if (!userOps.validateUsername(name)) {
            printErrorMessage(source, "Username must have at least 5 characters and contain only letters or underscores.");
        } else if (!userOps.validatePassword(password)) {
            printErrorMessage(source, "Password must have at least 5 characters, including a letter and a number.");
        } else if (!customerOps.validateEmail(email)) {
            printErrorMessage(source, "Email must look like name@domain.com.");
        } else if (!customerOps.validateMobile(mobile)) {
            printErrorMessage(source, "Mobile must be 10 digits and start with 04 or 03.");
        } else if (userOps.checkUsernameExist(name)) {
            printErrorMessage(source, "Username '" + name + "' already exists.");
        } else if (customerOps.registerCustomer(name, password, email, mobile)) {
            printMessage("Customer '" + name + "' registered successfully.");
        } else {
            printErrorMessage(source, "Registration failed.");
        }
    }

    private void updateProfileFlow() {
        String[] in = getUserInput("Enter attribute and new value (attribute: username, password, email or mobile): ", 2);
        String attribute = in[0].toLowerCase();
        if (!List.of("username", "password", "email", "mobile").contains(attribute)) {
            printErrorMessage("Update profile", "Unknown attribute '" + in[0] + "'. Use username, password, email or mobile.");
        } else if (in[1].isEmpty()) {
            printErrorMessage("Update profile", "A new value is required, e.g. email new@mail.com");
        } else if (customerOps.updateProfile(attribute, in[1], (Customer) currentUser)) {
            printMessage("Profile updated.");
            printObject(currentUser);
        } else {
            printErrorMessage("Update profile", "Invalid value for " + attribute + ": "
                    + updateRule(attribute));
        }
    }

    private String updateRule(String attribute) {
        switch (attribute) {
            case "username":
                return "at least 5 letters/underscores and not used by anyone else.";
            case "password":
                return "at least 5 characters with a letter and a number.";
            case "email":
                return "must look like name@domain.com.";
            default:
                return "10 digits starting with 04 or 03.";
        }
    }

    private void showProductsFlow(String keyword) {
        if (keyword.isEmpty()) {
            browse("customer", "Product", p -> productOps.getProductList(p), null);
            return;
        }
        List<Product> matches = productOps.getProductListByKeyword(keyword);
        if (matches.isEmpty()) {
            printMessage("No product name contains '" + keyword + "'.");
        } else {
            browse("customer", "Product", p -> new ProductListResult(matches, p), null);
        }
    }

    private void generateAllFigures() {
        safely("Category figure", () -> productOps.generateCategoryFigure());
        safely("Discount figure", () -> productOps.generateDiscountFigure());
        safely("Likes-count figure", () -> productOps.generateLikesCountFigure());
        safely("Discount/likes figure", () -> productOps.generateDiscountLikesCountFigure());
        safely("All-customers consumption figure", () -> orderOps.generateAllCustomersConsumptionFigure());
        safely("Top-10 best sellers figure", () -> orderOps.generateAllTop10BestSellersFigure());
        printMessage("Finished. Figures that were generated are saved in data/figure.");
    }

    private void deleteAllDataFlow() {
        String answer = getUserInput("This deletes ALL customers, products and orders (admins are kept). Type 'yes' to confirm: ", 1)[0];
        if (!answer.equalsIgnoreCase("yes")) {
            printMessage("Cancelled. Nothing was deleted.");
            return;
        }
        orderOps.deleteAllOrders();
        productOps.deleteAllProducts();
        customerOps.deleteAllCustomers();
        printMessage("All customers, products and orders were deleted.");
    }

    private void logout() {
        printMessage("Logged out. Goodbye, " + currentUser.getUserName() + ".");
        currentUser = null;
    }

    /**
     * Shows a list page by page. Commands: n (next), p (previous), a page number,
     * d id (delete, only when a deleter is given) and q (back to the menu).
     */
    private <T> void browse(String role, String listType,
                            IntFunction<? extends ListResult<T>> loader, Predicate<String> deleter) {
        int page = 1;
        while (true) {
            ListResult<T> result = loader.apply(page);
            page = result.getPageNumber();
            showList(role, listType, result.getList(), page, result.getTotalPages());
            String prompt = "Command: n = next, p = previous, <number> = go to page, "
                    + (deleter != null ? "d <id> = delete, " : "") + "q = back: ";
            String[] in = getUserInput(prompt, 2);
            String cmd = in[0].toLowerCase();
            if (cmd.equals("q")) {
                return;
            } else if (cmd.equals("n")) {
                if (page >= result.getTotalPages()) {
                    printErrorMessage(listType + " list", "You are already on the last page.");
                } else {
                    page++;
                }
            } else if (cmd.equals("p")) {
                if (page <= 1) {
                    printErrorMessage(listType + " list", "You are already on the first page.");
                } else {
                    page--;
                }
            } else if (cmd.equals("d") && deleter != null) {
                if (in[1].isEmpty()) {
                    printErrorMessage(listType + " list", "Please give an id, e.g. d p001");
                } else if (deleter.test(in[1])) {
                    printMessage(listType + " " + in[1] + " deleted.");
                } else {
                    printErrorMessage(listType + " list", "No " + listType.toLowerCase() + " with id '" + in[1] + "'.");
                }
            } else if (cmd.matches("\\d{1,6}")) {
                int target = Integer.parseInt(cmd);
                if (target < 1 || target > result.getTotalPages()) {
                    printErrorMessage(listType + " list", "Page must be between 1 and " + result.getTotalPages() + ".");
                } else {
                    page = target;
                }
            } else {
                printErrorMessage(listType + " list", "Unknown command '" + in[0] + "'.");
            }
        }
    }

    /** Runs one menu action; any failure becomes an error message instead of a crash. */
    private void safely(String source, Runnable action) {
        try {
            action.run();
        } catch (InputClosedException e) {
            throw e;
        } catch (RuntimeException e) {
            printErrorMessage(source, e.getMessage() != null ? e.getMessage() : e.toString());
        }
    }

    // ------------------------------------------------------------------ output

    public void showList(String userRole, String listType, List<?> objectList,
                         int pageNumber, int totalPages) {
        boolean admin = "admin".equals(userRole);
        System.out.println("--- " + listType + " list - page " + pageNumber + " of " + totalPages + " ---");
        if (objectList.isEmpty()) {
            System.out.println("(no records)");
        }
        int row = (pageNumber - 1) * ListResult.PAGE_SIZE;
        for (Object o : objectList) {
            row++;
            String line;
            if (o instanceof Product) {
                Product p = (Product) o;
                line = admin
                        ? String.format("%s | %s | %s | %s | price %.2f (was %.2f) | -%.2f%% | %d likes",
                        p.getProId(), p.getProModel(), p.getProCategory(), p.getProName(),
                        p.getProCurrentPrice(), p.getProRawPrice(), p.getProDiscount(), p.getProLikesCount())
                        : String.format("%s | %s | %s | price %.2f | %d likes",
                        p.getProId(), p.getProName(), p.getProCategory(),
                        p.getProCurrentPrice(), p.getProLikesCount());
            } else if (o instanceof Customer) {
                Customer c = (Customer) o;
                line = String.format("%s | %s | %s | %s | registered %s", c.getUserId(), c.getUserName(),
                        c.getUserEmail(), c.getUserMobile(), c.getUserRegisterTime());
            } else if (o instanceof Order) {
                Order ord = (Order) o;
                line = admin
                        ? String.format("%s | customer %s | product %s | %s", ord.getOrderId(), ord.getUserId(),
                        ord.getProId(), ord.getOrderTime())
                        : String.format("%s | product %s | %s", ord.getOrderId(), ord.getProId(), ord.getOrderTime());
            } else {
                line = String.valueOf(o);
            }
            System.out.println(String.format("%3d. ", row) + line);
        }
    }

    public void printErrorMessage(String errorSource, String errorMessage) {
        System.out.println("[ERROR] " + errorSource + ": " + errorMessage);
    }

    public void printMessage(String message) {
        System.out.println(message);
    }

    public void printObject(Object targetObject) {
        System.out.println(targetObject);
    }
}