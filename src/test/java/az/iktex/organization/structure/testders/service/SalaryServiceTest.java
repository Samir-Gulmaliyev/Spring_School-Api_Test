package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {

    private SalaryService salaryService;
    private Employee employee;

    @BeforeEach
    void setUp() {
        salaryService = new SalaryService();
        employee = new Employee();
        employee.setSalary(new BigDecimal("1000.00"));
    }

    @Test
    void raise_shouldIncreaseSalary() {
        BigDecimal result = salaryService.raise(employee, new BigDecimal("10"));

        assertEquals(new BigDecimal("1100.00"), result);
        assertEquals(new BigDecimal("1100.00"), employee.getSalary());
    }

    @Test
    void raise_shouldThrowWhenRaisePercentIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> salaryService.raise(employee, null)
        );
    }

    @Test
    void raise_shouldThrowWhenRaisePercentIsZero() {
        assertThrows(
                IllegalArgumentException.class,
                () -> salaryService.raise(employee, BigDecimal.ZERO)
        );
    }

    @Test
    void raise_shouldThrowWhenRaisePercentIsNegative() {
        assertThrows(
                IllegalArgumentException.class,
                () -> salaryService.raise(employee, new BigDecimal("-5"))
        );
    }

    @Test
    void raise_shouldThrowWhenNewSalaryExceedsLimit() {
        employee.setSalary(new BigDecimal("9900.00"));

        assertThrows(
                IllegalStateException.class,
                () -> salaryService.raise(employee, new BigDecimal("2"))
        );

        assertEquals(new BigDecimal("9900.00"), employee.getSalary());
    }

    @Test
    void raise_shouldAllowSalaryExactlyAtLimit() {
        employee.setSalary(new BigDecimal("5000.00"));

        BigDecimal result = salaryService.raise(employee, new BigDecimal("100"));

        assertEquals(new BigDecimal("10000.00"), result);
        assertEquals(new BigDecimal("10000.00"), employee.getSalary());
    }

    @Test
    void raise_shouldRoundResultHalfUp() {
        employee.setSalary(new BigDecimal("1000.00"));

        BigDecimal result = salaryService.raise(employee, new BigDecimal("12.345"));

        assertEquals(new BigDecimal("1123.50"), result);
    }

    @Test
    void raise_shouldHandleSmallRaisePercent() {
        BigDecimal result = salaryService.raise(employee, new BigDecimal("0.01"));

        assertEquals(new BigDecimal("1000.10"), result);
    }
}