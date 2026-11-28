import java.util.List;

/** Operations related to admins (singleton). */
public class AdminOperation {
    private static final AdminOperation INSTANCE = new AdminOperation();
    private static final String DEFAULT_NAME = "admin";
    private static final String DEFAULT_PASSWORD = "admin123";

    private AdminOperation() { }

    public static AdminOperation getInstance() {
        return INSTANCE;
    }

    /** Creates the default admin account (admin / admin123) unless it already exists. */
    public void registerAdmin() {
        UserOperation users = UserOperation.getInstance();
        if (users.checkUsernameExist(DEFAULT_NAME)) {
            return;
        }
        List<User> all = users.loadUsers();
        all.add(new Admin(users.generateUniqueUserId(), DEFAULT_NAME,
                users.encryptPassword(DEFAULT_PASSWORD), DataStore.now(), "admin"));
        users.saveUsers(all);
    }
}