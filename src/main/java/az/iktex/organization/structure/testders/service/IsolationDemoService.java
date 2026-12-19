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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IsolationDemoService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    public record SalaryReportResponse(
            BigDecimal firstAvg,
            BigDecimal secondAvg,
            String isolation
    ) {}

    public record EnrollIsolationResponse(
            Long courseId,
            Long studentId,
            long enrolledCountBefore,
            int capacity,
            String isolation,
            String status
    ) {}

    /**
     * D1 - Non-repeatable read:
     * Entity yox, JPQL AVG istifadə olunur ki, 1-ci səviyyə cache (persistence context)
     * eyni entity obyektini qaytarıb paralel dəyişikliyi gizlətməsin.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, readOnly = true)
    public BigDecimal readAverageSalaryReadCommitted(Long departmentId, long delayMs) {
        return executeSalaryReport(departmentId, delayMs);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
    public BigDecimal readAverageSalaryRepeatableRead(Long departmentId, long delayMs) {
        return executeSalaryReport(departmentId, delayMs);
    }

    public SalaryReportResponse getSalaryReport(Long departmentId, Isolation isolation, long delayMs) {
        ensureDepartmentExists(departmentId);
        BigDecimal firstAvg = readAverageOnce(departmentId, isolation);
        sleep(delayMs);
        BigDecimal secondAvg = readAverageOnce(departmentId, isolation);
        return new SalaryReportResponse(firstAvg, secondAvg, isolation.name());
    }

    private BigDecimal readAverageOnce(Long departmentId, Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> readAvgWithReadCommitted(departmentId);
            case REPEATABLE_READ -> readAvgWithRepeatableRead(departmentId);
            case SERIALIZABLE -> readAvgWithSerializable(departmentId);
            default -> readAvgWithReadCommitted(departmentId);
        };
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, readOnly = true)
    protected BigDecimal readAvgWithReadCommitted(Long departmentId) {
        return employeeRepository.findAverageSalaryByDepartmentId(departmentId);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
    protected BigDecimal readAvgWithRepeatableRead(Long departmentId) {
        return employeeRepository.findAverageSalaryByDepartmentId(departmentId);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE, readOnly = true)
    protected BigDecimal readAvgWithSerializable(Long departmentId) {
        return employeeRepository.findAverageSalaryByDepartmentId(departmentId);
    }

    private BigDecimal executeSalaryReport(Long departmentId, long delayMs) {
        ensureDepartmentExists(departmentId);
        BigDecimal avg = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        sleep(delayMs);
        return avg != null ? avg.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    /**
     * D2 - Lost update:
     * İşçini oxuyur, delayMs gözləyir və maaşı dirty checking ilə artırır.
     */
    public Employee raiseSalary(Long employeeId, BigDecimal amount, Isolation isolation, long delayMs) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }
        return switch (isolation) {
            case READ_COMMITTED -> raiseSalaryReadCommitted(employeeId, amount, delayMs);
            case REPEATABLE_READ -> raiseSalaryRepeatableRead(employeeId, amount, delayMs);
            case SERIALIZABLE -> raiseSalarySerializable(employeeId, amount, delayMs);
            default -> raiseSalaryReadCommitted(employeeId, amount, delayMs);
        };
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Employee raiseSalaryReadCommitted(Long employeeId, BigDecimal amount, long delayMs) {
        return applySalaryRaise(employeeId, amount, delayMs);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Employee raiseSalaryRepeatableRead(Long employeeId, BigDecimal amount, long delayMs) {
        return applySalaryRaise(employeeId, amount, delayMs);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Employee raiseSalarySerializable(Long employeeId, BigDecimal amount, long delayMs) {
        return applySalaryRaise(employeeId, amount, delayMs);
    }

    private Employee applySalaryRaise(Long employeeId, BigDecimal amount, long delayMs) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));
        sleep(delayMs);
        BigDecimal updated = employee.getSalary().add(amount);
        employee.setSalary(updated);
        return employee;
    }

    /**
     * D3 - Write skew:
     * Kursdakı tələbə sayını countByCoursesId ilə oxuyur, capacity ilə müqayisə edir,
     * delayMs gözləyir və yer varsa tələbəni kursa əlavə edir.
     */
    public EnrollIsolationResponse enrollWithIsolation(
            Long courseId,
            Long studentId,
            Isolation isolation,
            long delayMs
    ) {
        return switch (isolation) {
            case READ_COMMITTED -> enrollReadCommitted(courseId, studentId, delayMs);
            case REPEATABLE_READ -> enrollRepeatableRead(courseId, studentId, delayMs);
            case SERIALIZABLE -> enrollSerializable(courseId, studentId, delayMs);
            default -> enrollRepeatableRead(courseId, studentId, delayMs);
        };
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EnrollIsolationResponse enrollReadCommitted(Long courseId, Long studentId, long delayMs) {
        return applyEnrollment(courseId, studentId, Isolation.READ_COMMITTED, delayMs);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public EnrollIsolationResponse enrollRepeatableRead(Long courseId, Long studentId, long delayMs) {
        return applyEnrollment(courseId, studentId, Isolation.REPEATABLE_READ, delayMs);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public EnrollIsolationResponse enrollSerializable(Long courseId, Long studentId, long delayMs) {
        return applyEnrollment(courseId, studentId, Isolation.SERIALIZABLE, delayMs);
    }

    private EnrollIsolationResponse applyEnrollment(
            Long courseId,
            Long studentId,
            Isolation isolation,
            long delayMs
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Course not found: " + courseId));
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentId));

        long currentCount = studentRepository.countByCoursesId(courseId);
        if (currentCount >= course.getCapacity()) {
            throw new IllegalStateException("Course capacity exceeded for course " + courseId);
        }

        sleep(delayMs);

        student.addCourse(course);
        return new EnrollIsolationResponse(
                courseId,
                studentId,
                currentCount,
                course.getCapacity(),
                isolation.name(),
                "ENROLLED"
        );
    }

    private void ensureDepartmentExists(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " + departmentId));
        if (department.getId() == null) {
            throw new EntityNotFoundException("Department not found: " + departmentId);
        }
    }

    private void sleep(long delayMs) {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during isolation delay", ex);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, readOnly = true)
    public SalaryReportResponse salaryReportReadCommitted(Long departmentId, long delayMs) {
        return doSalaryReport(departmentId, Isolation.READ_COMMITTED, delayMs);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ, readOnly = true)
    public SalaryReportResponse salaryReportRepeatableRead(Long departmentId, long delayMs) {
        return doSalaryReport(departmentId, Isolation.REPEATABLE_READ, delayMs);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE, readOnly = true)
    public SalaryReportResponse salaryReportSerializable(Long departmentId, long delayMs) {
        return doSalaryReport(departmentId, Isolation.SERIALIZABLE, delayMs);
    }

    private SalaryReportResponse doSalaryReport(Long departmentId, Isolation isolation, long delayMs) {
        ensureDepartmentExists(departmentId);
        BigDecimal first = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        sleep(delayMs);
        BigDecimal second = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        BigDecimal firstAvg = first != null ? first.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal secondAvg = second != null ? second.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return new SalaryReportResponse(firstAvg, secondAvg, isolation.name());
    }
}
