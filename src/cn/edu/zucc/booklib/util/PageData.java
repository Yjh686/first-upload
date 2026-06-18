package cn.edu.zucc.booklib.util;

import java.util.List;

/**
 * 通用分页数据封装类
 * @param <T> 数据类型
 */
public class PageData<T> {
    // 分页基本信息
    private int currentPage;    // 当前页码
    private int pageSize;       // 每页显示条数
    private int totalCount;     // 总记录数
    private int totalPage;      // 总页数
    private List<T> data;       // 当前页数据列表

    // 构造方法
    public PageData(int currentPage, int pageSize, int totalCount, List<T> data) {
        this.currentPage = currentPage;
        this.pageSize = pageSize;
        this.totalCount = totalCount;
        this.data = data;

        // 自动计算总页数
        this.totalPage = (totalCount + pageSize - 1) / pageSize;
    }

    // 空构造方法
    public PageData() {
    }

    // Getter和Setter方法
    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getTotalPage() {
        return totalPage;
    }

    public void setTotalPage(int totalPage) {
        this.totalPage = totalPage;
    }

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    // 辅助方法：判断是否有上一页
    public boolean hasPreviousPage() {
        return currentPage > 1;
    }

    // 辅助方法：判断是否有下一页
    public boolean hasNextPage() {
        return currentPage < totalPage;
    }
}