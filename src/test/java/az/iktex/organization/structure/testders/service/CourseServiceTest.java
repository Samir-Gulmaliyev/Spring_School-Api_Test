
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.mapper.CourseMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private CourseService courseService;

    @Test
    void createCourse_shouldCreateSuccessfully() {
        CourseRequest request = mock(CourseRequest.class);
        Course course = new Course();
        Course saved = new Course();
        CourseResponse response = mock(CourseResponse.class);

        when(request.title()).thenReturn("Java");
        when(courseRepository.existsByTitle("Java")).thenReturn(false);
        when(courseMapper.toEntity(request)).thenReturn(course);
        when(courseRepository.save(course)).thenReturn(saved);
        when(courseMapper.toResponse(saved)).thenReturn(response);

        assertSame(response, courseService.createCourse(request));

        verify(courseRepository).save(course);
    }

    @Test
    void createCourse_shouldThrowWhenTitleExists() {
        CourseRequest request = mock(CourseRequest.class);
        when(request.title()).thenReturn("Java");
        when(courseRepository.existsByTitle("Java")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> courseService.createCourse(request));

        verify(courseMapper, never()).toEntity(any());
    }

    @Test
    void getAllCourses_shouldReturnCourses() {
        List<Course> courses = List.of(new Course());
        List<CourseResponse> responses = List.of(mock(CourseResponse.class));

        when(courseRepository.findAll()).thenReturn(courses);
        when(courseMapper.toResponseList(courses)).thenReturn(responses);

        assertSame(responses, courseService.getAllCourses());
    }

    @Test
    void getCourseById_shouldReturnCourse() {
        Course course = new Course();
        CourseResponse response = mock(CourseResponse.class);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseMapper.toResponse(course)).thenReturn(response);

        assertSame(response, courseService.getCourseById(1L));
    }

    @Test
    void getCourseById_shouldThrowWhenNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> courseService.getCourseById(1L));
    }

    @Test
    void getCoursesByStudentId_shouldReturnCourses() {
        Long studentId = 1L;
        List<Course> courses = List.of(new Course());
        List<CourseResponse> responses = List.of(mock(CourseResponse.class));

        when(studentRepository.existsById(studentId)).thenReturn(true);
        when(courseRepository.findCoursesByStudentId(studentId)).thenReturn(courses);
        when(courseMapper.toResponseList(courses)).thenReturn(responses);

        assertSame(responses, courseService.getCoursesByStudentId(studentId));
    }

    @Test
    void getCoursesByStudentId_shouldThrowWhenStudentNotFound() {
        when(studentRepository.existsById(1L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> courseService.getCoursesByStudentId(1L));

        verify(courseRepository, never()).findCoursesByStudentId(any());
    }

    @Test
    void getStudentsByCourseId_shouldReturnStudents() {
        Long courseId = 1L;
        List<Student> students = List.of(new Student());
        List<StudentResponse> responses = List.of(mock(StudentResponse.class));

        when(courseRepository.existsById(courseId)).thenReturn(true);
        when(courseRepository.findStudentsByCourseId(courseId)).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        assertSame(responses, courseService.getStudentsByCourseId(courseId));
    }

    @Test
    void getStudentsByCourseId_shouldThrowWhenCourseNotFound() {
        when(courseRepository.existsById(1L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> courseService.getStudentsByCourseId(1L));

        verify(courseRepository, never()).findStudentsByCourseId(any());
    }

    @Test
    void countStudentsByCourseId_shouldReturnCount() {
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(courseRepository.countStudentsByCourseId(1L)).thenReturn(5L);

        assertEquals(5L, courseService.countStudentsByCourseId(1L));
    }

    @Test
    void countStudentsByCourseId_shouldThrowWhenCourseNotFound() {
        when(courseRepository.existsById(1L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> courseService.countStudentsByCourseId(1L));

        verify(courseRepository, never()).countStudentsByCourseId(any());
    }

    @Test
    void updateCourse_shouldUpdateSuccessfully() {
        CourseRequest request = mock(CourseRequest.class);
        Course course = new Course();
        CourseResponse response = mock(CourseResponse.class);

        when(request.title()).thenReturn("Advanced Java");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseRepository.existsByTitleAndIdNot("Advanced Java", 1L)).thenReturn(false);
        when(courseMapper.toResponse(course)).thenReturn(response);

        assertSame(response, courseService.updateCourse(1L, request));

        verify(courseMapper).updateEntity(request, course);
    }

    @Test
    void updateCourse_shouldThrowWhenCourseNotFound() {
        CourseRequest request = mock(CourseRequest.class);
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> courseService.updateCourse(1L, request));
    }

    @Test
    void updateCourse_shouldThrowWhenTitleAlreadyUsed() {
        CourseRequest request = mock(CourseRequest.class);
        when(request.title()).thenReturn("Java");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));
        when(courseRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> courseService.updateCourse(1L, request));

        verify(courseMapper, never()).updateEntity(any(), any());
    }

    @Test
    void deleteCourse_shouldDeleteAndRemoveStudentRelations() {
        Course course = new Course();
        Student student = mock(Student.class);
        course.setStudents(Set.of(student));

        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));

        courseService.deleteCourse(1L);

        verify(student).removeCourse(course);
        verify(courseRepository).delete(course);
    }

    @Test
    void deleteCourse_shouldDeleteCourseWithoutStudents() {
        Course course = new Course();
        course.setStudents(Set.of());

        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));

        courseService.deleteCourse(1L);

        verify(courseRepository).delete(course);
    }

    @Test
    void deleteCourse_shouldThrowWhenCourseNotFound() {
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> courseService.deleteCourse(1L));

        verify(courseRepository, never()).delete(any());
    }
}
