package ru.mirea.visitpass.android.model;

import java.util.List;
import java.util.Map;

public class AnalyticsResponse {
    public long total;
    public long active;
    public long archived;
    public long escortCount;
    public double avgGuestCount;
    public List<EmployeeStat> byEmployee;
    public Map<String, Long> byStatus;
    public Map<String, Long> byRisk;

    public static class EmployeeStat {
        public String employeeId;
        public String employeeName;
        public long count;
    }
}
