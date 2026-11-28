import java.util.ArrayList;
import java.util.List;

public class CustomerListResult {
    private List<Customer> customerList;
    private int totalPage;
    private int currentPage;

    /**
     * Default constructor
     */
    public CustomerListResult() {
        this.customerList = new ArrayList<>();
        this.totalPage = 0;
        this.currentPage = 1;
    }

    /**
     * Constructor với customerList và totalPage (chuẩn phân trang phổ biến)
     */
    public CustomerListResult(List<Customer> customerList, int totalPage) {
        this.customerList = customerList;
        this.totalPage = totalPage;
        this.currentPage = 1;
    }

    /**
     * Constructor đầy đủ tham số
     */
    public CustomerListResult(List<Customer> customerList, int totalPage, int currentPage) {
        this.customerList = customerList;
        this.totalPage = totalPage;
        this.currentPage = currentPage;
    }

    // Getters and Setters
    public List<Customer> getCustomerList() {
        return customerList;
    }

    public void setCustomerList(List<Customer> customerList) {
        this.customerList = customerList;
    }

    public int getTotalPage() {
        return totalPage;
    }

    public void setTotalPage(int totalPage) {
        this.totalPage = totalPage;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    @Override
    public String toString() {
        return String.format("CustomerListResult{customerList=%s, totalPage=%d, currentPage=%d}",
                customerList, totalPage, currentPage);
    }
}