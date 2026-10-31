package ru.mirea.visitpass.android.model;

import java.util.List;

public class Page<T> {
    public List<T> content;
    public long totalElements;
    public int totalPages;
    public int number;
    public int size;
}
