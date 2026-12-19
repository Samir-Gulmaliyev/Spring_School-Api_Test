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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;
    private final SalaryService salaryService;
    private final AuditLogService auditLogService;

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Departament tapılmadı: ID = " + request.departmentId()));

        // Biznes qaydası: Eyni departamentdə eyni ad-soyadlı işçi təkrar yaradıla bilməz
        if (employeeRepository.existsByDepartmentIdAndNameAndSurname(request.departmentId(), request.name(), request.surname())) {
            throw new IllegalStateException("Bu departamentdə bu ad və soyadla işçi artıq mövcuddur!");
        }

        Employee employee = employeeMapper.toEntity(request);
        department.addEmployee(employee); // Helper metod iki tərəfli əlaqəni qurur

        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("İşçi tapılmadı: ID = " + id));
        return employeeMapper.toResponse(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesByDepartmentId(Long departmentId) {
        return employeeMapper.toResponseList(employeeRepository.findAllByDepartmentId(departmentId));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesBySalaryRange(BigDecimal min, BigDecimal max) {
        if (min.compareTo(max) > 0) {
            throw new IllegalArgumentException("min dəyəri max dəyərindən böyük ola bilməz!");
        }
        return employeeMapper.toResponseList(employeeRepository.findAllBySalaryBetween(min, max));
    }

    @Transactional(readOnly = true)
    public Double getAverageSalaryByDepartment(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new EntityNotFoundException("Departament tapılmadı: ID = " + departmentId);
        }
        return employeeRepository.getAverageSalaryByDepartmentId(departmentId);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("İşçi tapılmadı: ID = " + id));

        Department targetDepartment = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Departament tapılmadı: ID = " + request.departmentId()));

        // Unikal ad/soyad yoxlaması (başqa işçi nəzərə alınmaqla)
        if (employeeRepository.existsByDepartmentIdAndNameAndSurnameAndIdNot(
                request.departmentId(), request.name(), request.surname(), id)) {
            throw new IllegalStateException("Bu departamentdə eyni ad və soyadlı başqa işçi mövcuddur!");
        }

        // Əgər departament dəyişibsə, köhnə əlaqəni kəsib yeni departamentə əlavə edirik
        if (!employee.getDepartment().getId().equals(targetDepartment.getId())) {
            employee.getDepartment().removeEmployee(employee);
            targetDepartment.addEmployee(employee);
        }

        employeeMapper.updateEntity(request, employee);
        return employeeMapper.toResponse(employee);
    }

    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("İşçi tapılmadı: ID = " + id));

        // Departament qalmalıdır, işçinin əlaqəsini kəsib silirik
        employee.getDepartment().removeEmployee(employee);
        employeeRepository.delete(employee);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public EmployeeTransferResponse transfer(Long employeeId, EmployeeTransferRequest request) {
        try {
            if (request == null || request.departmentId() == null || request.raisePercent() == null) {
                throw new IllegalArgumentException("departmentId and raisePercent are required");
            }

            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + employeeId));

            Department targetDepartment = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Department not found with id: " + request.departmentId()));

            // Eyni departamentdə eyni ad-soyadlı işçi varsa yoxlama (6.4 biznes qaydası)
            if (!employee.getDepartment().getId().equals(targetDepartment.getId())) {
                boolean duplicateExists = employeeRepository.existsByNameAndSurnameAndDepartmentId(
                        employee.getName(),
                        employee.getSurname(),
                        targetDepartment.getId()
                );
                if (duplicateExists) {
                    throw new IllegalStateException(
                            "Employee with same name and surname already exists in department: " + targetDepartment.getName()
                    );
                }
            }

            // 1. Departamenti dəyiş
            employee.setDepartment(targetDepartment);

            // 2. Maaşı artır (10,000 limitini keçərsə IllegalStateException atır)
            BigDecimal updatedSalary = salaryService.raise(employee, request.raisePercent());

            // 3. Uğurlu audit qeydi (REQUIRES_NEW)
            auditLogService.log(
                    "TRANSFER",
                    "Employee",
                    employee.getId(),
                    AuditStatus.SUCCESS,
                    "Transferred to department " + targetDepartment.getName() + " with new salary " + updatedSalary
            );

            return new EmployeeTransferResponse(
                    employee.getId(),
                    employee.getName() + " " + employee.getSurname(),
                    targetDepartment.getId(),
                    targetDepartment.getName(),
                    updatedSalary,
                    "TRANSFERRED"
            );
        } catch (RuntimeException ex) {
            // Xəta halında ayrı tranzaksiyada FAILED audit yazılır və exception yenidən atılır
            auditLogService.log(
                    "TRANSFER",
                    "Employee",
                    employeeId,
                    AuditStatus.FAILED,
                    ex.getMessage()
            );
            throw ex;
        }
    }
}