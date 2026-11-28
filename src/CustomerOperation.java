import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Operations related to customers (singleton). */
public class CustomerOperation {
    private static final CustomerOperation INSTANCE = new CustomerOperation();
    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}");
    private static final Pattern MOBILE = Pattern.compile("0[34][0-9]{8}");

    private final UserOperation users = UserOperation.getInstance();

    private CustomerOperation() { }

    public static CustomerOperation getInstance() {
        return INSTANCE;
    }

    public boolean validateEmail(String userEmail) {
        return userEmail != null && EMAIL.matcher(userEmail).matches();
    }

    public boolean validateMobile(String userMobile) {
        return userMobile != null && MOBILE.matcher(userMobile).matches();
    }

    public boolean registerCustomer(String userName, String userPassword,
                                    String userEmail, String userMobile) {
        if (!users.validateUsername(userName) || !users.validatePassword(userPassword)
                || !validateEmail(userEmail) || !validateMobile(userMobile)
                || users.checkUsernameExist(userName)) {
            return false;
        }
        List<User> all = users.loadUsers();
        all.add(new Customer(users.generateUniqueUserId(), userName,
                users.encryptPassword(userPassword), DataStore.now(), "customer",
                userEmail, userMobile));
        users.saveUsers(all);
        return true;
    }

    /**
     * Updates one attribute (user_name, user_password, user_email or user_mobile; the short
     * forms username, password, email, mobile are accepted too) and saves it to the file.
     */
    public boolean updateProfile(String attributeName, String value, Customer customerObject) {
        if (attributeName == null || value == null || customerObject == null) {
            return false;
        }
        switch (attributeName.toLowerCase()) {
            case "user_name":
            case "username":
                if (!users.validateUsername(value)
                        || (!value.equals(customerObject.getUserName()) && users.checkUsernameExist(value))) {
                    return false;
                }
                customerObject.setUserName(value);
                break;
            case "user_password":
            case "password":
                if (!users.validatePassword(value)) {
                    return false;
                }
                customerObject.setUserPassword(users.encryptPassword(value));
                break;
            case "user_email":
            case "email":
                if (!validateEmail(value)) {
                    return false;
                }
                customerObject.setUserEmail(value);
                break;
            case "user_mobile":
            case "mobile":
                if (!validateMobile(value)) {
                    return false;
                }
                customerObject.setUserMobile(value);
                break;
            default:
                return false;
        }
        List<User> all = users.loadUsers();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getUserId().equals(customerObject.getUserId())) {
                all.set(i, customerObject);
                users.saveUsers(all);
                return true;
            }
        }
        return false;
    }

    public boolean deleteCustomer(String customerId) {
        List<User> all = users.loadUsers();
        boolean removed = all.removeIf(u -> u instanceof Customer && u.getUserId().equals(customerId));
        if (removed) {
            users.saveUsers(all);
        }
        return removed;
    }

    public CustomerListResult getCustomerList(int pageNumber) {
        List<Customer> customers = new ArrayList<>();
        for (User u : users.loadUsers()) {
            if (u instanceof Customer) {
                customers.add((Customer) u);
            }
        }
        return new CustomerListResult(customers, pageNumber);
    }

    /** Removes every customer; admin accounts are kept. */
    public void deleteAllCustomers() {
        List<User> all = users.loadUsers();
        all.removeIf(u -> u instanceof Customer);
        users.saveUsers(all);
    }
}