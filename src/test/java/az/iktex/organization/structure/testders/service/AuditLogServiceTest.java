
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuditLog;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void log_shouldSaveAuditLog() {
        auditLogService.log(
                "CREATE",
                "Employee",
                1L,
                AuditStatus.SUCCESS,
                "Employee created"
        );

        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    void log_shouldSaveFailedStatus() {
        auditLogService.log(
                "UPDATE",
                "Employee",
                2L,
                AuditStatus.FAILED,
                "Update failed"
        );

        verify(auditLogRepository).save(argThat(log ->
                log.getStatus() == AuditStatus.FAILED
        ));
    }
}
