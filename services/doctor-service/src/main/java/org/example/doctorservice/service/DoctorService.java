package org.example.doctorservice.service;

import org.example.doctorservice.dto.DoctorCreateRequest;
import org.example.doctorservice.dto.DoctorResponse;
import org.example.doctorservice.dto.DoctorSearchRequest;
import org.example.doctorservice.dto.DoctorUpdateRequest;
import org.springframework.data.domain.Page;

public interface DoctorService {

    DoctorResponse create(DoctorCreateRequest request);

    Page<DoctorResponse> search(DoctorSearchRequest request);

    DoctorResponse getById(Long id);

    DoctorResponse update(Long id, DoctorUpdateRequest request);

    void softDelete(Long id);
}
