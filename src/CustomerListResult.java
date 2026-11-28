import java.util.List;

public class CustomerListResult extends ListResult<Customer> {
    public CustomerListResult(List<Customer> all, int requestedPage) { super(all, requestedPage); }
}