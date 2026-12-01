package org.example.doctorservice.dto;

import org.example.doctorservice.domain.enums.DoctorStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class DoctorSearchRequest {

    private String name;
    private String specialty;
    private DoctorStatus status;
    @Min(0)
    private int page;
    @Min(1)
    @Max(100)
    private int size = 20;
    private String sortBy = "fullName";
    private String sortDirection = "ASC";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public DoctorStatus getStatus() {
        return status;
    }

    public void setStatus(DoctorStatus status) {
        this.status = status;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public String getSortDirection() {
        return sortDirection;
    }

    public void setSortDirection(String sortDirection) {
        this.sortDirection = sortDirection;
    }
}
