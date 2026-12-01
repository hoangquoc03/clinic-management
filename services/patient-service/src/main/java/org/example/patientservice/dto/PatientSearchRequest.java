package org.example.patientservice.dto;

import org.example.patientservice.enums.BloodGroup;
import org.example.patientservice.enums.Gender;
import org.example.patientservice.enums.PatientStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class PatientSearchRequest {
    private String keyword;
    private String patientCode;
    private String email;
    private String phoneNumber;
    private Gender gender;
    private PatientStatus status;
    private BloodGroup bloodGroup;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfBirthFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfBirthTo;

    @Min(0)
    private int page;

    @Min(1)
    @Max(100)
    private int size = 10;

    private String sortBy = "createdAt";
    private String sortDirection = "DESC";

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getPatientCode() { return patientCode; }
    public void setPatientCode(String patientCode) { this.patientCode = patientCode; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public PatientStatus getStatus() { return status; }
    public void setStatus(PatientStatus status) { this.status = status; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public LocalDate getDateOfBirthFrom() { return dateOfBirthFrom; }
    public void setDateOfBirthFrom(LocalDate dateOfBirthFrom) { this.dateOfBirthFrom = dateOfBirthFrom; }
    public LocalDate getDateOfBirthTo() { return dateOfBirthTo; }
    public void setDateOfBirthTo(LocalDate dateOfBirthTo) { this.dateOfBirthTo = dateOfBirthTo; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }
    public String getSortDirection() { return sortDirection; }
    public void setSortDirection(String sortDirection) { this.sortDirection = sortDirection; }
}
