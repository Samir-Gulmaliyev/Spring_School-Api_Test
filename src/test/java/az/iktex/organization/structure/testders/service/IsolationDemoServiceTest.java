
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Isolation;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IsolationDemoServiceTest {

    @Mock private DepartmentRepository departmentRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private StudentRepository studentRepository;

    @InjectMocks
    private IsolationDemoService service;

    @Test
    void readAverageSalaryReadCommitted_shouldReturnRoundedAverage() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(new BigDecimal("2500.456"));

        assertEquals(new BigDecimal("2500.46"),
                service.readAverageSalaryReadCommitted(1L, 0));
    }

    @Test
    void readAverageSalaryRepeatableRead_shouldReturnZeroWhenAverageNull() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(null);

        assertEquals(BigDecimal.ZERO,
                service.readAverageSalaryRepeatableRead(1L, 0));
    }

    @Test
    void getSalaryReport_shouldReturnBothAverages() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(new BigDecimal("1000.456"), new BigDecimal("1500.456"));

        var result = service.getSalaryReport(1L, Isolation.READ_COMMITTED, 0);

        assertEquals(new BigDecimal("1000.456"), result.firstAvg());
        assertEquals(new BigDecimal("1500.456"), result.secondAvg());
        assertEquals("READ_COMMITTED", result.isolation());
    }

    @Test
    void getSalaryReport_shouldThrowWhenDepartmentNotFound() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.getSalaryReport(1L, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void getSalaryReport_shouldThrowWhenDepartmentIdIsNull() {
        Department department = new Department();

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));

        assertThrows(EntityNotFoundException.class,
                () -> service.getSalaryReport(1L, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void raiseSalary_shouldRaiseWithReadCommitted() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        Employee result = service.raiseSalary(1L, BigDecimal.valueOf(500),
                Isolation.READ_COMMITTED, 0);

        assertEquals(new BigDecimal("2500"), result.getSalary());
    }

    @Test
    void raiseSalary_shouldRaiseWithRepeatableRead() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        Employee result = service.raiseSalary(1L, BigDecimal.valueOf(500),
                Isolation.REPEATABLE_READ, 0);

        assertEquals(new BigDecimal("2500"), result.getSalary());
    }

    @Test
    void raiseSalary_shouldRaiseWithSerializable() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        Employee result = service.raiseSalary(1L, BigDecimal.valueOf(500),
                Isolation.SERIALIZABLE, 0);

        assertEquals(new BigDecimal("2500"), result.getSalary());
    }

    @Test
    void raiseSalary_shouldUseDefaultIsolationBranch() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        Employee result = service.raiseSalary(1L, BigDecimal.valueOf(500),
                Isolation.READ_UNCOMMITTED, 0);

        assertEquals(new BigDecimal("2500"), result.getSalary());
    }

    @Test
    void raiseSalary_shouldRejectNullAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> service.raiseSalary(1L, null, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void raiseSalary_shouldRejectZeroAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> service.raiseSalary(1L, BigDecimal.ZERO, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void raiseSalary_shouldRejectNegativeAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> service.raiseSalary(1L, BigDecimal.valueOf(-10), Isolation.READ_COMMITTED, 0));
    }

    @Test
    void raiseSalary_shouldThrowWhenEmployeeNotFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.raiseSalary(1L, BigDecimal.TEN, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void raiseSalaryReadCommitted_shouldWork() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertSame(employee, service.raiseSalaryReadCommitted(1L, BigDecimal.TEN, 0));
    }

    @Test
    void raiseSalaryRepeatableRead_shouldWork() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertSame(employee, service.raiseSalaryRepeatableRead(1L, BigDecimal.TEN, 0));
    }

    @Test
    void raiseSalarySerializable_shouldWork() {
        Employee employee = employeeWithSalary();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertSame(employee, service.raiseSalarySerializable(1L, BigDecimal.TEN, 0));
    }

    @Test
    void enrollWithIsolation_shouldEnrollReadCommitted() {
        var result = prepareEnrollment(Isolation.READ_COMMITTED);

        assertEquals("ENROLLED", result.status());
        assertEquals("READ_COMMITTED", result.isolation());
    }

    @Test
    void enrollWithIsolation_shouldEnrollRepeatableRead() {
        var result = prepareEnrollment(Isolation.REPEATABLE_READ);

        assertEquals("REPEATABLE_READ", result.isolation());
    }

    @Test
    void enrollWithIsolation_shouldEnrollSerializable() {
        var result = prepareEnrollment(Isolation.SERIALIZABLE);

        assertEquals("SERIALIZABLE", result.isolation());
    }

    @Test
    void enrollWithIsolation_shouldUseDefaultBranch() {
        var result = prepareEnrollment(Isolation.READ_UNCOMMITTED);

        assertEquals("REPEATABLE_READ", result.isolation());
    }

    @Test
    void enrollReadCommitted_shouldEnrollStudent() {
        prepareEnrollment(Isolation.READ_COMMITTED);
    }

    @Test
    void enrollRepeatableRead_shouldEnrollStudent() {
        prepareEnrollment(Isolation.REPEATABLE_READ);
    }

    @Test
    void enrollSerializable_shouldEnrollStudent() {
        prepareEnrollment(Isolation.SERIALIZABLE);
    }

    @Test
    void enrollWithIsolation_shouldThrowWhenCourseNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.enrollWithIsolation(1L, 2L, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void enrollWithIsolation_shouldThrowWhenStudentNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course()));
        when(studentRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.enrollWithIsolation(1L, 2L, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void enrollWithIsolation_shouldThrowWhenCapacityReached() {
        Course course = course();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findById(2L)).thenReturn(Optional.of(new Student()));
        when(studentRepository.countByCoursesId(1L)).thenReturn(30L);

        assertThrows(IllegalStateException.class,
                () -> service.enrollWithIsolation(1L, 2L, Isolation.READ_COMMITTED, 0));
    }

    @Test
    void salaryReportReadCommitted_shouldReturnReport() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(new BigDecimal("1000.456"), new BigDecimal("1200.456"));

        var result = service.salaryReportReadCommitted(1L, 0);

        assertEquals(new BigDecimal("1000.46"), result.firstAvg());
        assertEquals(new BigDecimal("1200.46"), result.secondAvg());
        assertEquals("READ_COMMITTED", result.isolation());
    }

    @Test
    void salaryReportRepeatableRead_shouldReturnReport() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(null, new BigDecimal("1200"));

        var result = service.salaryReportRepeatableRead(1L, 0);

        assertEquals(BigDecimal.ZERO, result.firstAvg());
        assertEquals(new BigDecimal("1200.00"), result.secondAvg());
        assertEquals("REPEATABLE_READ", result.isolation());
    }

    @Test
    void salaryReportSerializable_shouldReturnReport() {
        Department department = new Department();
        department.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(new BigDecimal("2000"), new BigDecimal("2200"));

        var result = service.salaryReportSerializable(1L, 0);

        assertEquals(new BigDecimal("2000.00"), result.firstAvg());
        assertEquals(new BigDecimal("2200.00"), result.secondAvg());
        assertEquals("SERIALIZABLE", result.isolation());
    }

    @Test
    void salaryReport_shouldThrowWhenDepartmentNotFound() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.salaryReportReadCommitted(1L, 0));
    }

    private Employee employeeWithSalary() {
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setSalary(new BigDecimal("2000"));
        return employee;
    }

    private Course course() {
        Course course = new Course();
        course.setCapacity(30);
        return course;
    }

    private IsolationDemoService.EnrollIsolationResponse prepareEnrollment(Isolation isolation) {
        Course course = course();
        Student student = new Student();

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findById(2L)).thenReturn(Optional.of(student));
        when(studentRepository.countByCoursesId(1L)).thenReturn(10L);

        var result = service.enrollWithIsolation(1L, 2L, isolation, 0);

        assertTrue(student.getCourses().contains(course));
        assertEquals(10L, result.enrolledCountBefore());
        assertEquals(30, result.capacity());

        return result;
    }
}
