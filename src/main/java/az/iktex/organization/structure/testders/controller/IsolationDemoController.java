package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.service.IsolationDemoService;
import az.iktex.organization.structure.testders.service.IsolationDemoService.EnrollIsolationResponse;
import az.iktex.organization.structure.testders.service.IsolationDemoService.SalaryReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/isolation")
@RequiredArgsConstructor
public class IsolationDemoController {

    private final IsolationDemoService isolationDemoService;
    private final EmployeeMapper employeeMapper;

    // D1 - Non-repeatable read
    @GetMapping("/departments/{id}/salary-report")
    public ResponseEntity<SalaryReportResponse> getDepartmentSalaryReport(
            @PathVariable Long id,
            @RequestParam(defaultValue = "READ_COMMITTED") Isolation isolation,
            @RequestParam(defaultValue = "8000") long delayMs
    ) {
        SalaryReportResponse response = switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.salaryReportReadCommitted(id, delayMs);
            case REPEATABLE_READ -> isolationDemoService.salaryReportRepeatableRead(id, delayMs);
            case SERIALIZABLE -> isolationDemoService.salaryReportSerializable(id, delayMs);
            default -> isolationDemoService.salaryReportReadCommitted(id, delayMs);
        };
        return ResponseEntity.ok(response);
    }

    // D2 - Lost update
    @PostMapping("/employees/{id}/raise")
    public ResponseEntity<EmployeeResponse> raiseSalary(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam(defaultValue = "READ_COMMITTED") Isolation isolation,
            @RequestParam(defaultValue = "8000") long delayMs
    ) {
        Employee updated = switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.raiseSalaryReadCommitted(id, amount, delayMs);
            case REPEATABLE_READ -> isolationDemoService.raiseSalaryRepeatableRead(id, amount, delayMs);
            case SERIALIZABLE -> isolationDemoService.raiseSalarySerializable(id, amount, delayMs);
            default -> isolationDemoService.raiseSalaryReadCommitted(id, amount, delayMs);
        };
        return ResponseEntity.ok(employeeMapper.toResponse(updated));
    }

    // D3 - Write skew
    @PostMapping("/courses/{courseId}/enroll/{studentId}")
    public ResponseEntity<EnrollIsolationResponse> enrollStudent(
            @PathVariable Long courseId,
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "REPEATABLE_READ") Isolation isolation,
            @RequestParam(defaultValue = "8000") long delayMs
    ) {
        EnrollIsolationResponse response = switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.enrollReadCommitted(courseId, studentId, delayMs);
            case REPEATABLE_READ -> isolationDemoService.enrollRepeatableRead(courseId, studentId, delayMs);
            case SERIALIZABLE -> isolationDemoService.enrollSerializable(courseId, studentId, delayMs);
            default -> isolationDemoService.enrollRepeatableRead(courseId, studentId, delayMs);
        };
        return ResponseEntity.ok(response);
    }
}