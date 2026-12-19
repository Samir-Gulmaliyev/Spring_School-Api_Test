package az.iktex.organization.structure.testders.response;

import java.math.BigDecimal;

public record EmployeeTransferResponse(
        Long employeeId,
        String fullName,
        Long departmentId,
        String departmentName,
        BigDecimal newSalary,
        String status
) {}