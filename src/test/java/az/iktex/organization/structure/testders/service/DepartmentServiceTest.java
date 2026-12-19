
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.request.DepartmentRequest;
import az.iktex.organization.structure.testders.response.DepartmentResponse;
import az.iktex.organization.structure.testders.response.DepartmentWithEmployeesResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void createDepartment_shouldCreateSuccessfully() {
        DepartmentRequest request = new DepartmentRequest("IT", "Baku", "0501234567");
        Department department = new Department();
        Department saved = new Department();
        DepartmentResponse response = new DepartmentResponse(1L, "IT", "Baku", "0501234567");

        when(departmentRepository.existsByName("IT")).thenReturn(false);
        when(departmentMapper.toEntity(request)).thenReturn(department);
        when(departmentRepository.save(department)).thenReturn(saved);
        when(departmentMapper.toResponse(saved)).thenReturn(response);

        assertSame(response, departmentService.createDepartment(request));

        verify(departmentRepository).save(department);
    }

    @Test
    void createDepartment_shouldThrowWhenNameExists() {
        DepartmentRequest request = new DepartmentRequest("IT", "Baku", "0501234567");

        when(departmentRepository.existsByName("IT")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> departmentService.createDepartment(request));

        verify(departmentMapper, never()).toEntity(any());
        verify(departmentRepository, never()).save(any());
    }

    @Test
    void getDepartmentWithEmployees_shouldReturnDepartment() {
        Department department = new Department();
        DepartmentWithEmployeesResponse response = mock(DepartmentWithEmployeesResponse.class);

        when(departmentRepository.findByIdWithEmployees(1L))
                .thenReturn(Optional.of(department));
        when(departmentMapper.toWithEmployeesResponse(department)).thenReturn(response);

        assertSame(response, departmentService.getDepartmentWithEmployees(1L));
    }

    @Test
    void getDepartmentWithEmployees_shouldThrowWhenNotFound() {
        when(departmentRepository.findByIdWithEmployees(1L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> departmentService.getDepartmentWithEmployees(1L));
    }

    @Test
    void getAllDepartments_shouldReturnList() {
        List<Department> departments = List.of(new Department());
        List<DepartmentResponse> responses = List.of(
                new DepartmentResponse(1L, "IT", "Baku", "0501234567")
        );

        when(departmentRepository.findAll()).thenReturn(departments);
        when(departmentMapper.toResponseList(departments)).thenReturn(responses);

        assertSame(responses, departmentService.getAllDepartments());
    }

    @Test
    void getDepartmentsWithoutEmployees_shouldReturnList() {
        List<Department> departments = List.of(new Department());
        List<DepartmentResponse> responses = List.of(
                new DepartmentResponse(1L, "HR", "Baku", "0501234567")
        );

        when(departmentRepository.findDepartmentsWithoutEmployees()).thenReturn(departments);
        when(departmentMapper.toResponseList(departments)).thenReturn(responses);

        assertSame(responses, departmentService.getDepartmentsWithoutEmployees());
    }

    @Test
    void updateDepartment_shouldUpdateSuccessfully() {
        DepartmentRequest request = new DepartmentRequest("HR", "Ganja", "0501234567");
        Department department = new Department();
        DepartmentResponse response = new DepartmentResponse(1L, "HR", "Ganja", "0501234567");

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(departmentRepository.existsByNameAndIdNot("HR", 1L)).thenReturn(false);
        when(departmentMapper.toResponse(department)).thenReturn(response);

        assertSame(response, departmentService.updateDepartment(1L, request));

        verify(departmentMapper).updateEntity(request, department);
    }

    @Test
    void updateDepartment_shouldThrowWhenNotFound() {
        DepartmentRequest request = new DepartmentRequest("HR", "Ganja", "0501234567");

        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> departmentService.updateDepartment(1L, request));

        verify(departmentMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateDepartment_shouldThrowWhenNameAlreadyUsed() {
        DepartmentRequest request = new DepartmentRequest("HR", "Ganja", "0501234567");

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(new Department()));
        when(departmentRepository.existsByNameAndIdNot("HR", 1L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> departmentService.updateDepartment(1L, request));

        verify(departmentMapper, never()).updateEntity(any(), any());
    }

    @Test
    void deleteDepartment_shouldDeleteWhenNoEmployees() {
        Department department = new Department();

        when(departmentRepository.findByIdWithEmployees(1L))
                .thenReturn(Optional.of(department));

        departmentService.deleteDepartment(1L);

        verify(departmentRepository).delete(department);
    }

    @Test
    void deleteDepartment_shouldThrowWhenEmployeesExist() {
        Department department = new Department();
        department.getEmployees().add(new Employee());

        when(departmentRepository.findByIdWithEmployees(1L))
                .thenReturn(Optional.of(department));

        assertThrows(IllegalStateException.class,
                () -> departmentService.deleteDepartment(1L));

        verify(departmentRepository, never()).delete(any());
    }

    @Test
    void deleteDepartment_shouldThrowWhenNotFound() {
        when(departmentRepository.findByIdWithEmployees(1L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> departmentService.deleteDepartment(1L));

        verify(departmentRepository, never()).delete(any());
    }
}
