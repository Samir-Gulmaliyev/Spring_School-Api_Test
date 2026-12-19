package az.iktex.organization.structure.testders.service;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveSeat(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Course not found: " + courseId));
        long enrolledCount = studentRepository.countByCoursesId(courseId);
        if (enrolledCount >= course.getCapacity()) {
            throw new IllegalStateException("Course capacity reached for course " + courseId);
        }
    }
}
