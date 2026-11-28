import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/** Operations related to users (singleton). */
public class UserOperation {
    private static final UserOperation INSTANCE = new UserOperation();
    private static final String CHARS =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z_]{5,}");

    private final Random random = new SecureRandom();

    private UserOperation() { }

    public static UserOperation getInstance() {
        return INSTANCE;
    }

    /** Reads every user (customers and admins) from data/users.txt. */
    public List<User> loadUsers() {
        List<User> users = new ArrayList<>();
        for (String line : DataStore.readLines(DataStore.USERS)) {
            Map<String, String> f = DataStore.parse(line);
            if (!f.containsKey("user_id")) {
                continue;
            }
            String role = f.getOrDefault("user_role", "customer");
            if ("admin".equals(role)) {
                users.add(new Admin(f.get("user_id"), f.get("user_name"), f.get("user_password"),
                        f.get("user_register_time"), role));
            } else {
                users.add(new Customer(f.get("user_id"), f.get("user_name"), f.get("user_password"),
                        f.get("user_register_time"), role,
                        f.getOrDefault("user_email", ""), f.getOrDefault("user_mobile", "")));
            }
        }
        return users;
    }

    /** Overwrites data/users.txt with the given users. */
    public void saveUsers(List<User> users) {
        List<String> lines = new ArrayList<>();
        for (User u : users) {
            lines.add(u.toString());
        }
        DataStore.writeLines(DataStore.USERS, lines);
    }

    public String generateUniqueUserId() {
        List<String> used = new ArrayList<>();
        for (User u : loadUsers()) {
            used.add(u.getUserId());
        }
        String id;
        do {
            StringBuilder sb = new StringBuilder("u_");
            for (int i = 0; i < 10; i++) {
                sb.append(random.nextInt(10));
            }
            id = sb.toString();
        } while (used.contains(id));
        return id;
    }

    public String encryptPassword(String userPassword) {
        StringBuilder sb = new StringBuilder("^^");
        for (int i = 0; i < userPassword.length(); i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
            sb.append(userPassword.charAt(i));
        }
        return sb.append("$$").toString();
    }

    /**
     * Reverses {@link #encryptPassword(String)}. A stored value that does not follow the
     * encryption format (length of the body not divisible by 3) is returned unchanged.
     */
    public String decryptPassword(String encryptedPassword) {
        if (encryptedPassword == null || !encryptedPassword.startsWith("^^")
                || !encryptedPassword.endsWith("$$") || encryptedPassword.length() < 4) {
            return encryptedPassword;
        }
        String body = encryptedPassword.substring(2, encryptedPassword.length() - 2);
        if (body.length() % 3 != 0) {
            return encryptedPassword;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 2; i < body.length(); i += 3) {
            sb.append(body.charAt(i));
        }
        return sb.toString();
    }

    public boolean checkUsernameExist(String userName) {
        for (User u : loadUsers()) {
            if (u.getUserName().equals(userName)) {
                return true;
            }
        }
        return false;
    }

    public boolean validateUsername(String userName) {
        return userName != null && USERNAME.matcher(userName).matches();
    }

    public boolean validatePassword(String userPassword) {
        if (userPassword == null || userPassword.length() < 5 || userPassword.contains("\"")) {
            return false;
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : userPassword.toCharArray()) {
            if (Character.isLetter(c)) {
                letter = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            }
        }
        return letter && digit;
    }

    public User login(String userName, String userPassword) {
        for (User u : loadUsers()) {
            if (u.getUserName().equals(userName)
                    && decryptPassword(u.getUserPassword()).equals(userPassword)) {
                return u;
            }
        }
        return null;
    }
}
