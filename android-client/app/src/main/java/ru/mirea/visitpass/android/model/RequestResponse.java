package ru.mirea.visitpass.android.model;

import java.util.Set;

public class RequestResponse {
    public String id;
    public String requestCode;
    public long version;
    public VisitorPart visitor;
    public HostPart host;
    public String purpose;
    public String visitDate;
    public String timeFrom;
    public String timeTo;
    public String status;
    public String passNumber;
    public String arrivedAt;
    public String leftAt;
    public int guestCount;
    public boolean needsEscort;
    public String risk;
    public boolean archived;
    public Set<String> tags;
    public String createdAt;
    public String updatedAt;

    public static class VisitorPart {
        public String fullName;
        public String documentType;
        public String documentNumber;
    }

    public static class HostPart {
        public String id;
        public String fullName;
        public String department;
    }
}
