package ru.mirea.visitpass.android.model;

import java.util.Set;

public class CreateRequestDto {
    public String visitorFullName;
    public String visitorDocumentType;
    public String visitorDocumentNumber;
    public String hostEmployeeId;
    public String purpose;
    public String visitDate;
    public String timeFrom;
    public String timeTo;
    public String status;
    public Integer guestCount;
    public Boolean needsEscort;
    public Set<String> tags;
}
