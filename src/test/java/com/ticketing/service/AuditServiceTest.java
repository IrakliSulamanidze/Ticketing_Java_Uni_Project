package com.ticketing.service;

import com.ticketing.TestData;
import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.AuditEntry;
import com.ticketing.repository.AuditEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditEntryRepository auditEntryRepository;

    @InjectMocks
    private AuditService auditService;

    @Test
    void recordSavesWhoDidWhat() {
        // act
        auditService.record("laura@example.com", "CHANGE_PRICES", "EVT-0001 from 25 / 15 to 30 / 18");

        // assert
        ArgumentCaptor<AuditEntry> saved = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditEntryRepository).save(saved.capture());
        assertEquals("laura@example.com", saved.getValue().getActor());
        assertEquals("CHANGE_PRICES", saved.getValue().getAction());
    }

    @Test
    void organizerCannotReadTheAuditLog() {
        assertThrows(UnauthorizedActionException.class, () -> auditService.findAll(TestData.organizer("Laura")));
    }
}
