package az.iktex.organization.structure.testders.request;

import java.math.BigDecimal;

public record EmployeeTransferRequest(
        Long departmentId,
        BigDecimal raisePercent
) {}