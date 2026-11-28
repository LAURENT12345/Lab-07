import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Operations related to products (singleton). */
public class ProductOperation {
    private static final ProductOperation INSTANCE = new ProductOperation();
    /** Raw product data delivered with the lab. */
    private static final Path SOURCE = Paths.get("product.txt");

    private ProductOperation() { }

    public static ProductOperation getInstance() {
        return INSTANCE;
    }

    private List<Product> loadProducts() {
        List<Product> products = new ArrayList<>();
        for (String line : DataStore.readLines(DataStore.PRODUCTS)) {
            Map<String, String> f = DataStore.parse(line);
            if (f.containsKey("pro_id")) {
                products.add(new Product(f.get("pro_id"), f.get("pro_model"), f.get("pro_category"),
                        f.get("pro_name"), Double.parseDouble(f.get("pro_current_price")),
                        Double.parseDouble(f.get("pro_raw_price")),
                        Double.parseDouble(f.get("pro_discount")),
                        Integer.parseInt(f.get("pro_likes_count"))));
            }
        }
        return products;
    }

    private void saveProducts(List<Product> products) {
        List<String> lines = new ArrayList<>();
        for (Product p : products) {
            lines.add(p.toString());
        }
        DataStore.writeLines(DataStore.PRODUCTS, lines);
    }

    /** Loads product.txt into data/products.txt. Does nothing if products are already stored. */
    public void extractProductsFromFiles() {
        if (!DataStore.readLines(DataStore.PRODUCTS).isEmpty()) {
            return;
        }
        List<Product> products = new ArrayList<>();
        for (String line : DataStore.readLines(SOURCE)) {
            Map<String, String> f = DataStore.parse(line);
            try {
                products.add(new Product(f.get("pro_id"), f.get("pro_model"), f.get("pro_category"),
                        f.get("pro_name"), Double.parseDouble(f.get("pro_current_price")),
                        Double.parseDouble(f.get("pro_raw_price")),
                        Double.parseDouble(f.get("pro_discount")),
                        Integer.parseInt(f.get("pro_likes_count"))));
            } catch (NumberFormatException | NullPointerException e) {
                // skip a malformed line
            }
        }
        saveProducts(products);
    }

    public ProductListResult getProductList(int pageNumber) {
        return new ProductListResult(loadProducts(), pageNumber);
    }

    public boolean deleteProduct(String productId) {
        List<Product> products = loadProducts();
        boolean removed = products.removeIf(p -> p.getProId().equals(productId));
        if (removed) {
            saveProducts(products);
        }
        return removed;
    }

    public List<Product> getProductListByKeyword(String keyword) {
        String key = keyword.toLowerCase(Locale.ROOT);
        List<Product> result = new ArrayList<>();
        for (Product p : loadProducts()) {
            if (p.getProName().toLowerCase(Locale.ROOT).contains(key)) {
                result.add(p);
            }
        }
        return result;
    }

    public Product getProductById(String productId) {
        for (Product p : loadProducts()) {
            if (p.getProId().equals(productId)) {
                return p;
            }
        }
        return null;
    }

    // TODO (Person 2): the four figure methods below are placeholders until the charts exist.

    public void generateCategoryFigure() {
        throw new UnsupportedOperationException("Category figure is not implemented yet");
    }

    public void generateDiscountFigure() {
        throw new UnsupportedOperationException("Discount figure is not implemented yet");
    }

    public void generateLikesCountFigure() {
        throw new UnsupportedOperationException("Likes-count figure is not implemented yet");
    }

    public void generateDiscountLikesCountFigure() {
        throw new UnsupportedOperationException("Discount/likes figure is not implemented yet");
    }

    public void deleteAllProducts() {
        saveProducts(new ArrayList<>());
    }
}