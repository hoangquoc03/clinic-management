package org.example.doctorservice;

import org.example.doctorservice.controller.DoctorScheduleController;
import org.example.doctorservice.domain.enums.ScheduleStatus;
import org.example.doctorservice.dto.ScheduleResponse;
import org.example.doctorservice.exception.GlobalExceptionHandler;
import org.example.doctorservice.exception.ResourceNotFoundException;
import org.example.doctorservice.service.DoctorScheduleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.DayOfWeek;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DoctorScheduleControllerTest {

    @Mock
    private DoctorScheduleService scheduleService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DoctorScheduleController(scheduleService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getExistingScheduleReturnsOkAndResponse() throws Exception {
        when(scheduleService.get(2L, 1L)).thenReturn(new ScheduleResponse(
                1L, 2L, DayOfWeek.MONDAY, null, null, 30,
                null, null, ScheduleStatus.ACTIVE, null, null));

        mockMvc.perform(get("/api/v1/doctors/2/schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.doctorId").value(2));
        verify(scheduleService).get(2L, 1L);
    }

    @Test
    void getMissingScheduleReturnsNotFound() throws Exception {
        when(scheduleService.get(2L, 99L))
                .thenThrow(new ResourceNotFoundException("Schedule 99 was not found"));

        mockMvc.perform(get("/api/v1/doctors/2/schedules/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getScheduleOwnedByAnotherDoctorReturnsNotFound() throws Exception {
        when(scheduleService.get(2L, 1L))
                .thenThrow(new ResourceNotFoundException("Schedule 1 was not found for doctor 2"));

        mockMvc.perform(get("/api/v1/doctors/2/schedules/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/v1/doctors/2/schedules/1"))
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(scheduleService);
    }

    @Test
    void unknownScheduleUrlReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/doctors/2/schedules/1/unknown"))
                .andExpect(status().isNotFound());
    }
}
