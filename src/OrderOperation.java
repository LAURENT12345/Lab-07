import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Operations related to orders (singleton). */
public class OrderOperation {
    private static final OrderOperation INSTANCE = new OrderOperation();
    private static final String[] TEST_NAMES = {"alice", "brian", "chloe", "david", "emma",
            "frank", "grace", "henry", "irene", "jack"};

    private final Random random = new Random();

    private OrderOperation() { }

    public static OrderOperation getInstance() {
        return INSTANCE;
    }

    private List<Order> loadOrders() {
        List<Order> orders = new ArrayList<>();
        for (String line : DataStore.readLines(DataStore.ORDERS)) {
            Map<String, String> f = DataStore.parse(line);
            if (f.containsKey("order_id")) {
                orders.add(new Order(f.get("order_id"), f.get("user_id"),
                        f.get("pro_id"), f.get("order_time")));
            }
        }
        return orders;
    }

    private void saveOrders(List<Order> orders) {
        List<String> lines = new ArrayList<>();
        for (Order o : orders) {
            lines.add(o.toString());
        }
        DataStore.writeLines(DataStore.ORDERS, lines);
    }

    public String generateUniqueOrderId() {
        List<String> used = new ArrayList<>();
        for (Order o : loadOrders()) {
            used.add(o.getOrderId());
        }
        String id;
        do {
            id = String.format("o_%05d", random.nextInt(100000));
        } while (used.contains(id));
        return id;
    }

    /** Creates an order for an existing customer and product. A null time means "now". */
    public boolean createAnOrder(String customerId, String productId, String createTime) {
        boolean customerExists = false;
        for (User u : UserOperation.getInstance().loadUsers()) {
            if (u instanceof Customer && u.getUserId().equals(customerId)) {
                customerExists = true;
                break;
            }
        }
        if (!customerExists || ProductOperation.getInstance().getProductById(productId) == null) {
            return false;
        }
        List<Order> orders = loadOrders();
        orders.add(new Order(generateUniqueOrderId(), customerId, productId,
                createTime == null ? DataStore.now() : createTime));
        saveOrders(orders);
        return true;
    }

    public boolean deleteOrder(String orderId) {
        List<Order> orders = loadOrders();
        boolean removed = orders.removeIf(o -> o.getOrderId().equals(orderId));
        if (removed) {
            saveOrders(orders);
        }
        return removed;
    }

    /** Orders of one customer; a null or empty customerId returns the orders of everyone. */
    public OrderListResult getOrderList(String customerId, int pageNumber) {
        List<Order> result = new ArrayList<>();
        for (Order o : loadOrders()) {
            if (customerId == null || customerId.isEmpty() || o.getUserId().equals(customerId)) {
                result.add(o);
            }
        }
        return new OrderListResult(result, pageNumber);
    }

    /** Creates 10 test customers and 50-200 orders for each, spread over the 12 months. */
    public void generateTestOrderData() {
        List<Product> products = new ArrayList<>();
        ProductListResult first = ProductOperation.getInstance().getProductList(1);
        for (int p = 1; p <= first.getTotalPages(); p++) {
            products.addAll(ProductOperation.getInstance().getProductList(p).getList());
        }
        if (products.isEmpty()) {
            throw new IllegalStateException("There are no products to order");
        }
        CustomerOperation customers = CustomerOperation.getInstance();
        UserOperation users = UserOperation.getInstance();
        for (String name : TEST_NAMES) {
            String userName = "test_" + name;
            customers.registerCustomer(userName, "Test12345", name + "@example.com",
                    String.format("04%08d", random.nextInt(100000000)));
            String customerId = null;
            for (User u : users.loadUsers()) {
                if (u.getUserName().equals(userName)) {
                    customerId = u.getUserId();
                }
            }
            int count = 50 + random.nextInt(151);
            for (int i = 0; i < count; i++) {
                LocalDateTime time = LocalDateTime.of(2025, 1 + random.nextInt(12),
                        1 + random.nextInt(28), random.nextInt(24), random.nextInt(60), random.nextInt(60));
                createAnOrder(customerId, products.get(random.nextInt(products.size())).getProId(),
                        DataStore.format(time));
            }
        }
    }

    // TODO (Person 2): the figure methods below are placeholders until the charts exist.

    public void generateSingleCustomerConsumptionFigure(String customerId) {
        throw new UnsupportedOperationException("Customer consumption figure is not implemented yet");
    }

    public void generateAllCustomersConsumptionFigure() {
        throw new UnsupportedOperationException("All-customers consumption figure is not implemented yet");
    }

    public void generateAllTop10BestSellersFigure() {
        throw new UnsupportedOperationException("Top-10 best sellers figure is not implemented yet");
    }

    public void deleteAllOrders() {
        saveOrders(new ArrayList<>());
    }
}