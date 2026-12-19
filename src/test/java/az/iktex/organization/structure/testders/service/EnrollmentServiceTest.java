
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void reserveSeat_shouldReserveWhenCapacityAvailable() {
        Course course = new Course();
        course.setCapacity(30);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.countByCoursesId(1L)).thenReturn(20L);

        assertDoesNotThrow(() -> enrollmentService.reserveSeat(1L));

        verify(courseRepository).findById(1L);
        verify(studentRepository).countByCoursesId(1L);
    }

    @Test
    void reserveSeat_shouldThrowWhenCourseNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> enrollmentService.reserveSeat(1L));

        verify(studentRepository, never()).countByCoursesId(any());
    }

    @Test
    void reserveSeat_shouldThrowWhenCapacityReached() {
        Course course = new Course();
        course.setCapacity(30);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.countByCoursesId(1L)).thenReturn(30L);

        assertThrows(IllegalStateException.class,
                () -> enrollmentService.reserveSeat(1L));
    }

    @Test
    void reserveSeat_shouldThrowWhenCapacityExceeded() {
        Course course = new Course();
        course.setCapacity(30);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.countByCoursesId(1L)).thenReturn(31L);

        assertThrows(IllegalStateException.class,
                () -> enrollmentService.reserveSeat(1L));
    }
}

