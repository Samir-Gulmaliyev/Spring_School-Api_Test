
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.mapper.AuthorMapper;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.request.AuthorRequest;
import az.iktex.organization.structure.testders.response.AuthorResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private AuthorMapper authorMapper;

    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private AuthorService authorService;

    @Test
    void createAuthor_success() {
        AuthorRequest request = new AuthorRequest("John", "Smith", "USA");
        Author author = new Author();
        AuthorResponse response = new AuthorResponse(1L, "John", "Smith", "USA", List.of());

        when(authorMapper.toEntity(request)).thenReturn(author);
        when(authorRepository.save(author)).thenReturn(author);
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertEquals(response, authorService.createAuthor(request));
    }

    @Test
    void createAuthor_duplicate() {
        AuthorRequest request = new AuthorRequest("John", "Smith", "USA");
        when(authorRepository.existsByNameAndSurname("John", "Smith")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> authorService.createAuthor(request));
    }

    @Test
    void getAuthorById_success() {
        Author author = new Author();
        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.of(author));

        AuthorResponse response = new AuthorResponse(1L, "John", "Smith", "USA", List.of());
        when(authorMapper.toDetailResponse(author, bookMapper)).thenReturn(response);

        assertEquals(response, authorService.getAuthorById(1L));
    }

    @Test
    void getAuthorById_notFound() {
        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> authorService.getAuthorById(1L));
    }

    @Test
    void getAllAuthors_byCountry() {
        when(authorRepository.findAllByCountry("USA")).thenReturn(List.of());
        when(authorMapper.toResponseList(List.of())).thenReturn(List.of());

        assertTrue(authorService.getAllAuthors("USA").isEmpty());
    }

    @Test
    void getAllAuthors_all() {
        when(authorRepository.findAll()).thenReturn(List.of());
        when(authorMapper.toResponseList(List.of())).thenReturn(List.of());

        assertTrue(authorService.getAllAuthors(null).isEmpty());
    }

    @Test
    void getAuthorsWithoutBooks_success() {
        when(authorRepository.findAuthorsWithoutBooks()).thenReturn(List.of());
        when(authorMapper.toResponseList(List.of())).thenReturn(List.of());

        assertTrue(authorService.getAuthorsWithoutBooks().isEmpty());
    }

    @Test
    void getBooksByAuthorId_success() {
        Author author = new Author();
        author.setAuthorBooks(List.of());

        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.of(author));
        when(bookMapper.toResponseList(any())).thenReturn(List.of());

        assertTrue(authorService.getBooksByAuthorId(1L).isEmpty());
    }

    @Test
    void getBooksByAuthorId_notFound() {
        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> authorService.getBooksByAuthorId(1L));
    }

    @Test
    void updateAuthor_success() {
        Author author = new Author();
        AuthorRequest request = new AuthorRequest("John", "Smith", "USA");
        AuthorResponse response = new AuthorResponse(1L, "John", "Smith", "USA", List.of());

        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertEquals(response, authorService.updateAuthor(1L, request));
        verify(authorMapper).updateEntity(request, author);
    }

    @Test
    void updateAuthor_duplicate() {
        AuthorRequest request = new AuthorRequest("John", "Smith", "USA");
        when(authorRepository.findById(1L)).thenReturn(Optional.of(new Author()));
        when(authorRepository.existsByNameAndSurnameAndIdNot("John", "Smith", 1L))
                .thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> authorService.updateAuthor(1L, request));
    }

    @Test
    void updateAuthor_notFound() {
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> authorService.updateAuthor(1L,
                        new AuthorRequest("John", "Smith", "USA")));
    }

    @Test
    void deleteAuthor_success() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));

        authorService.deleteAuthor(1L);

        verify(authorRepository).delete(author);
    }

    @Test
    void deleteAuthor_notFound() {
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> authorService.deleteAuthor(1L));
    }
}
