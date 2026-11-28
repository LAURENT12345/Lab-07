import java.util.List;

public class OrderListResult extends ListResult<Order> {
    public OrderListResult(List<Order> all, int requestedPage) { super(all, requestedPage); }
}