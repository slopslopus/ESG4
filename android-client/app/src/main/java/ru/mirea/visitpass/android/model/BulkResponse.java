package ru.mirea.visitpass.android.model;

import java.util.List;

public class BulkResponse {
    public List<String> succeeded;
    public List<BulkFailure> failed;

    public static class BulkFailure {
        public String id;
        public String error;
    }
}
