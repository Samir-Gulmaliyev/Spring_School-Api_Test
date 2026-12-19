package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalaryService {

    private static final BigDecimal MAX_SALARY = BigDecimal.valueOf(10000);

    @Transactional(propagation = Propagation.REQUIRED)
    public BigDecimal raise(Employee employee, BigDecimal raisePercent) {
        if (raisePercent == null || raisePercent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("raisePercent must be positive");
        }
        BigDecimal multiplier = BigDecimal.ONE.add(
                raisePercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
        );
        BigDecimal newSalary = employee.getSalary().multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
        if (newSalary.compareTo(MAX_SALARY) > 0) {
            throw new IllegalStateException("New salary " + newSalary + " exceeds limit " + MAX_SALARY);
        }
        employee.setSalary(newSalary);
        return newSalary;
    }
}
