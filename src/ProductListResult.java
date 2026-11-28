import java.util.List;

public class ProductListResult extends ListResult<Product> {
    public ProductListResult(List<Product> all, int requestedPage) { super(all, requestedPage); }
}