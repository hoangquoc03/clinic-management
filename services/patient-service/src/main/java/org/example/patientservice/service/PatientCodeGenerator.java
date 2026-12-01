package org.example.patientservice.service;

import org.example.patientservice.repository.PatientRepository;
import org.example.patientservice.exception.DuplicateResourceException;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class PatientCodeGenerator {
    private final PatientRepository patientRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public PatientCodeGenerator(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public String generate() {
        for (int attempt = 0; attempt < 10; attempt++) {
            long value = secureRandom.nextLong() & Long.MAX_VALUE;
            String code = "PAT-" + Long.toUnsignedString(value, 36).toUpperCase();
            if (!patientRepository.existsByPatientCodeIgnoreCase(code)) {
                return code;
            }
        }
        throw new DuplicateResourceException("Unable to generate a unique patient code");
    }
}
