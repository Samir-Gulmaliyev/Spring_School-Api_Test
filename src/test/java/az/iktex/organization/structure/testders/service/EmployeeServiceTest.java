
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.EmployeeTransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.EmployeeTransferResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private EmployeeMapper employeeMapper;
    @Mock private SalaryService salaryService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void createEmployee_shouldCreateSuccessfully() {
        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2000), 1L);
        Department department = new Department();
        department.setId(1L);
        Employee employee = new Employee();
        Employee saved = new Employee();
        EmployeeResponse response = mock(EmployeeResponse.class);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByDepartmentIdAndNameAndSurname(1L, "Ali", "Aliyev")).thenReturn(false);
        when(employeeMapper.toEntity(request)).thenReturn(employee);
        when(employeeRepository.save(employee)).thenReturn(saved);
        when(employeeMapper.toResponse(saved)).thenReturn(response);

        assertSame(response, employeeService.createEmployee(request));
        assertSame(department, employee.getDepartment());
        verify(employeeRepository).save(employee);
    }

    @Test
    void createEmployee_shouldThrowWhenDepartmentNotFound() {
        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2000), 1L);
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.createEmployee(request));
    }

    @Test
    void createEmployee_shouldThrowWhenDuplicateExists() {
        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2000), 1L);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(new Department()));
        when(employeeRepository.existsByDepartmentIdAndNameAndSurname(1L, "Ali", "Aliyev")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> employeeService.createEmployee(request));
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() {
        Employee employee = new Employee();
        EmployeeResponse response = mock(EmployeeResponse.class);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertSame(response, employeeService.getEmployeeById(1L));
    }

    @Test
    void getEmployeeById_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.getEmployeeById(1L));
    }

    @Test
    void getEmployeesByDepartmentId_shouldReturnList() {
        List<Employee> employees = List.of(new Employee());
        List<EmployeeResponse> responses = List.of(mock(EmployeeResponse.class));
        when(employeeRepository.findAllByDepartmentId(1L)).thenReturn(employees);
        when(employeeMapper.toResponseList(employees)).thenReturn(responses);

        assertSame(responses, employeeService.getEmployeesByDepartmentId(1L));
    }

    @Test
    void getEmployeesBySalaryRange_shouldReturnList() {
        BigDecimal min = BigDecimal.valueOf(1000);
        BigDecimal max = BigDecimal.valueOf(3000);
        List<Employee> employees = List.of(new Employee());
        List<EmployeeResponse> responses = List.of(mock(EmployeeResponse.class));

        when(employeeRepository.findAllBySalaryBetween(min, max)).thenReturn(employees);
        when(employeeMapper.toResponseList(employees)).thenReturn(responses);

        assertSame(responses, employeeService.getEmployeesBySalaryRange(min, max));
    }

    @Test
    void getEmployeesBySalaryRange_shouldThrowWhenMinGreaterThanMax() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.getEmployeesBySalaryRange(
                        BigDecimal.valueOf(3000), BigDecimal.valueOf(1000)));

        verify(employeeRepository, never()).findAllBySalaryBetween(any(), any());
    }

    @Test
    void getAverageSalaryByDepartment_shouldReturnAverage() {
        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.getAverageSalaryByDepartmentId(1L)).thenReturn(2500.0);

        assertEquals(2500.0, employeeService.getAverageSalaryByDepartment(1L));
    }

    @Test
    void getAverageSalaryByDepartment_shouldThrowWhenDepartmentNotFound() {
        when(departmentRepository.existsById(1L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> employeeService.getAverageSalaryByDepartment(1L));
    }

    @Test
    void updateEmployee_shouldUpdateWithoutDepartmentChange() {
        Department department = new Department();
        department.setId(1L);
        Employee employee = new Employee();
        employee.setDepartment(department);

        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 1L);
        EmployeeResponse response = mock(EmployeeResponse.class);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByDepartmentIdAndNameAndSurnameAndIdNot(1L, "Ali", "Aliyev", 1L))
                .thenReturn(false);
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertSame(response, employeeService.updateEmployee(1L, request));

        verify(employeeMapper).updateEntity(request, employee);
        verify(departmentRepository, never()).save(any());
    }

    @Test
    void updateEmployee_shouldChangeDepartment() {
        Department oldDepartment = new Department();
        oldDepartment.setId(1L);
        Department newDepartment = new Department();
        newDepartment.setId(2L);

        Employee employee = new Employee();
        employee.setDepartment(oldDepartment);

        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 2L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(newDepartment));
        when(employeeRepository.existsByDepartmentIdAndNameAndSurnameAndIdNot(2L, "Ali", "Aliyev", 1L))
                .thenReturn(false);
        when(employeeMapper.toResponse(employee)).thenReturn(mock(EmployeeResponse.class));

        employeeService.updateEmployee(1L, request);

        assertFalse(oldDepartment.getEmployees().contains(employee));
        assertTrue(newDepartment.getEmployees().contains(employee));
        assertSame(newDepartment, employee.getDepartment());
    }

    @Test
    void updateEmployee_shouldThrowWhenEmployeeNotFound() {
        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 1L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.updateEmployee(1L, request));
    }

    @Test
    void updateEmployee_shouldThrowWhenDepartmentNotFound() {
        Employee employee = new Employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());

        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 2L);

        assertThrows(EntityNotFoundException.class, () -> employeeService.updateEmployee(1L, request));
    }

    @Test
    void updateEmployee_shouldThrowWhenDuplicateExists() {
        Employee employee = new Employee();
        employee.setDepartment(new Department());

        EmployeeRequest request = new EmployeeRequest("Ali", "Aliyev", BigDecimal.valueOf(2500), 2L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(new Department()));
        when(employeeRepository.existsByDepartmentIdAndNameAndSurnameAndIdNot(2L, "Ali", "Aliyev", 1L))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> employeeService.updateEmployee(1L, request));
    }

    @Test
    void deleteEmployee_shouldDeleteAndDetachDepartment() {
        Department department = new Department();
        Employee employee = new Employee();
        department.addEmployee(employee);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        employeeService.deleteEmployee(1L);

        assertNull(employee.getDepartment());
        verify(employeeRepository).delete(employee);
    }

    @Test
    void deleteEmployee_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.deleteEmployee(1L));
        verify(employeeRepository, never()).delete(any());
    }

    @Test
    void transfer_shouldTransferSuccessfully() {
        Department oldDepartment = new Department();
        oldDepartment.setId(1L);
        Department targetDepartment = new Department();
        targetDepartment.setId(2L);
        targetDepartment.setName("IT");

        Employee employee = new Employee();
        employee.setId(10L);
        employee.setName("Ali");
        employee.setSurname("Aliyev");
        employee.setDepartment(oldDepartment);

        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, BigDecimal.valueOf(10));

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(targetDepartment));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Aliyev", 2L))
                .thenReturn(false);
        when(salaryService.raise(employee, BigDecimal.valueOf(10))).thenReturn(BigDecimal.valueOf(2200));

        EmployeeTransferResponse response = employeeService.transfer(10L, request);

        assertEquals("TRANSFERRED", response.status());
        assertEquals(2L, response.departmentId());
        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(10L),
                eq(AuditStatus.SUCCESS), anyString());
    }

    @Test
    void transfer_shouldThrowWhenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> employeeService.transfer(10L, null));

        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(10L),
                eq(AuditStatus.FAILED), anyString());
    }

    @Test
    void transfer_shouldThrowWhenDepartmentIdIsNull() {
        EmployeeTransferRequest request = new EmployeeTransferRequest(null, BigDecimal.TEN);

        assertThrows(IllegalArgumentException.class, () -> employeeService.transfer(10L, request));
    }

    @Test
    void transfer_shouldThrowWhenRaisePercentIsNull() {
        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, null);

        assertThrows(IllegalArgumentException.class, () -> employeeService.transfer(10L, request));
    }

    @Test
    void transfer_shouldThrowWhenEmployeeNotFound() {
        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, BigDecimal.TEN);
        when(employeeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.transfer(10L, request));
    }

    @Test
    void transfer_shouldThrowWhenDepartmentNotFound() {
        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, BigDecimal.TEN);
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(new Employee()));
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> employeeService.transfer(10L, request));
    }

    @Test
    void transfer_shouldThrowWhenDuplicateInTargetDepartment() {
        Department oldDepartment = new Department();
        oldDepartment.setId(1L);
        Department targetDepartment = new Department();
        targetDepartment.setId(2L);
        targetDepartment.setName("IT");

        Employee employee = new Employee();
        employee.setName("Ali");
        employee.setSurname("Aliyev");
        employee.setDepartment(oldDepartment);

        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, BigDecimal.TEN);

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(targetDepartment));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Aliyev", 2L))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> employeeService.transfer(10L, request));
    }

    @Test
    void transfer_shouldSkipDuplicateCheckWhenSameDepartment() {
        Department department = new Department();
        department.setId(1L);
        department.setName("IT");

        Employee employee = new Employee();
        employee.setId(10L);
        employee.setName("Ali");
        employee.setSurname("Aliyev");
        employee.setDepartment(department);

        EmployeeTransferRequest request = new EmployeeTransferRequest(1L, BigDecimal.TEN);

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(salaryService.raise(employee, BigDecimal.TEN)).thenReturn(BigDecimal.valueOf(2200));

        employeeService.transfer(10L, request);

        verify(employeeRepository, never()).existsByNameAndSurnameAndDepartmentId(any(), any(), any());
    }

    @Test
    void transfer_shouldAuditFailureWhenSalaryRaiseFails() {
        Department oldDepartment = new Department();
        oldDepartment.setId(1L);
        Department targetDepartment = new Department();
        targetDepartment.setId(2L);
        targetDepartment.setName("IT");

        Employee employee = new Employee();
        employee.setId(10L);
        employee.setName("Ali");
        employee.setSurname("Aliyev");
        employee.setDepartment(oldDepartment);

        EmployeeTransferRequest request = new EmployeeTransferRequest(2L, BigDecimal.TEN);

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(targetDepartment));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Aliyev", 2L))
                .thenReturn(false);
        when(salaryService.raise(employee, BigDecimal.TEN))
                .thenThrow(new IllegalStateException("Salary limit exceeded"));

        assertThrows(IllegalStateException.class, () -> employeeService.transfer(10L, request));

        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(10L),
                eq(AuditStatus.FAILED), eq("Salary limit exceeded"));
    }
}
