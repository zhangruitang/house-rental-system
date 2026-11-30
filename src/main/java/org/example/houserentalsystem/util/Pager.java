package org.example.houserentalsystem.util;

import java.util.List;

/** 客户端分页。数据量小，接口统一按固定页容量切分。 */
public class Pager<T> {

    private final int pageSize;
    private List<T> data = List.of();
    private int page = 1;

    public Pager(int pageSize) {
        this.pageSize = pageSize;
    }

    public void setData(List<T> data) {
        this.data = data == null ? List.of() : data;
        this.page = 1;
    }

    public List<T> pageItems() {
        int from = Math.min((page - 1) * pageSize, data.size());
        int to = Math.min(from + pageSize, data.size());
        return data.subList(from, to);
    }

    public int pages() {
        return Math.max(1, (data.size() + pageSize - 1) / pageSize);
    }

    public int getPage() {
        return page;
    }

    public int total() {
        return data.size();
    }

    public void first() {
        page = 1;
    }

    public void previous() {
        page = Math.max(1, page - 1);
    }

    public void next() {
        page = Math.min(pages(), page + 1);
    }

    public String label(String unit) {
        return "共 " + data.size() + " " + unit + "，第 " + page + " / " + pages() + " 页";
    }
}