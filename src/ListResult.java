import java.util.ArrayList;
import java.util.List;

/** One page of a list plus the current page number and the total number of pages. */
public abstract class ListResult<T> {
    public static final int PAGE_SIZE = 10;

    private final List<T> list;
    private final int pageNumber;
    private final int totalPages;

    /** Cuts the requested page out of {@code all}; an out-of-range page is clamped. */
    protected ListResult(List<T> all, int requestedPage) {
        this.totalPages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.pageNumber = Math.min(Math.max(1, requestedPage), totalPages);
        int from = Math.min(all.size(), (pageNumber - 1) * PAGE_SIZE);
        int to = Math.min(all.size(), from + PAGE_SIZE);
        this.list = new ArrayList<>(all.subList(from, to));
    }

    public List<T> getList() { return list; }
    public int getPageNumber() { return pageNumber; }
    public int getTotalPages() { return totalPages; }
}