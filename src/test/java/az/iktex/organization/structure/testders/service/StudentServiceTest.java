package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.StudentRequest;
import az.iktex.organization.structure.testders.response.StudentResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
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
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private StudentService studentService;

    private Student student;
    private Course course;
    private StudentRequest request;
    private StudentResponse response;

    @BeforeEach
    void setUp() {
        student = new Student();
        course = new Course();
        request = mock(StudentRequest.class);
        response = mock(StudentResponse.class);
    }

    @Test
    void createStudent_shouldReturnStudentResponse() {
        when(studentMapper.toEntity(request)).thenReturn(student);
        when(studentRepository.save(student)).thenReturn(student);
        when(studentMapper.toResponse(student)).thenReturn(response);

        StudentResponse result = studentService.createStudent(request);

        assertSame(response, result);
        verify(studentMapper).toEntity(request);
        verify(studentRepository).save(student);
        verify(studentMapper).toResponse(student);
    }

    @Test
    void getStudentWithCourses_shouldReturnStudentResponse() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(studentMapper.toDetailResponse(student)).thenReturn(response);

        StudentResponse result = studentService.getStudentWithCourses(1L);

        assertSame(response, result);
        verify(studentMapper).toDetailResponse(student);
    }

    @Test
    void getStudentWithCourses_shouldThrowWhenStudentNotFound() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.getStudentWithCourses(1L));

        verifyNoInteractions(studentMapper);
    }

    @Test
    void getAllStudents_shouldReturnStudentList() {
        List<Student> students = List.of(student);
        List<StudentResponse> responses = List.of(response);

        when(studentRepository.findAll()).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        List<StudentResponse> result = studentService.getAllStudents();

        assertSame(responses, result);
        verify(studentMapper).toResponseList(students);
    }

    @Test
    void getStudentsWithoutCourses_shouldReturnStudentList() {
        List<Student> students = List.of(student);
        List<StudentResponse> responses = List.of(response);

        when(studentRepository.findStudentsWithoutCourses()).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        List<StudentResponse> result = studentService.getStudentsWithoutCourses();

        assertSame(responses, result);
        verify(studentMapper).toResponseList(students);
    }

    @Test
    void updateStudent_shouldUpdateAndReturnResponse() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(studentMapper.toResponse(student)).thenReturn(response);

        StudentResponse result = studentService.updateStudent(1L, request);

        assertSame(response, result);
        verify(studentMapper).updateEntity(request, student);
        verify(studentMapper).toResponse(student);
    }

    @Test
    void updateStudent_shouldThrowWhenStudentNotFound() {
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.updateStudent(1L, request));

        verify(studentMapper, never()).updateEntity(any(), any());
    }

    @Test
    void deleteStudent_shouldDeleteStudent() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));

        studentService.deleteStudent(1L);

        verify(studentRepository).delete(student);
    }

    @Test
    void deleteStudent_shouldThrowWhenStudentNotFound() {
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.deleteStudent(1L));

        verify(studentRepository, never()).delete(any());
    }

    @Test
    void enrollCourse_shouldEnrollStudent() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(false);

        studentService.enrollCourse(1L, 2L);

        assertTrue(student.getCourses().contains(course));
    }

    @Test
    void enrollCourse_shouldThrowWhenStudentNotFound() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.enrollCourse(1L, 2L));

        verifyNoInteractions(courseRepository);
    }

    @Test
    void enrollCourse_shouldThrowWhenCourseNotFound() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.enrollCourse(1L, 2L));

        verify(studentRepository, never()).existsByIdAndCoursesId(anyLong(), anyLong());
    }

    @Test
    void enrollCourse_shouldThrowWhenAlreadyEnrolled() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(1L, 2L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> studentService.enrollCourse(1L, 2L));

        assertFalse(student.getCourses().contains(course));
    }

    @Test
    void unenrollCourse_shouldRemoveCourse() {
        course.setId(2L);
        student.addCourse(course);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        studentService.unenrollCourse(1L, 2L);

        assertFalse(student.getCourses().contains(course));
    }

    @Test
    void unenrollCourse_shouldThrowWhenStudentNotFound() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.unenrollCourse(1L, 2L));

        verifyNoInteractions(courseRepository);
    }

    @Test
    void unenrollCourse_shouldThrowWhenCourseNotFound() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> studentService.unenrollCourse(1L, 2L));
    }

    @Test
    void unenrollCourse_shouldThrowWhenStudentIsNotEnrolled() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        assertThrows(IllegalStateException.class,
                () -> studentService.unenrollCourse(1L, 2L));

        assertFalse(student.getCourses().contains(course));
    }
}