
package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.*;
import az.iktex.organization.structure.testders.mapper.*;
import az.iktex.organization.structure.testders.repository.*;
import az.iktex.organization.structure.testders.request.BookRequest;
import az.iktex.organization.structure.testders.response.BookResponse;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock BookRepository bookRepository;
    @Mock AuthorRepository authorRepository;
    @Mock AuthorBookRepository authorBookRepository;
    @Mock BookMapper bookMapper;
    @Mock AuthorMapper authorMapper;

    @InjectMocks
    BookService bookService;

    @Test
    void createBook_success() {
        BookRequest request = new BookRequest("Java", BigDecimal.TEN, 300);
        Book book = new Book();
        BookResponse response = new BookResponse(1L, "Java", BigDecimal.TEN, 300, List.of());

        when(bookMapper.toEntity(request)).thenReturn(book);
        when(bookRepository.save(book)).thenReturn(book);
        when(bookMapper.toResponse(book)).thenReturn(response);

        assertEquals(response, bookService.createBook(request));
    }

    @Test
    void createBook_duplicate() {
        BookRequest request = new BookRequest("Java", BigDecimal.TEN, 300);
        when(bookRepository.existsByTitle("Java")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> bookService.createBook(request));
    }

    @Test
    void getBookById_success() {
        Book book = new Book();
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));

        BookResponse response = new BookResponse(1L, "Java", BigDecimal.TEN, 300, List.of());
        when(bookMapper.toDetailResponse(book, authorMapper)).thenReturn(response);

        assertEquals(response, bookService.getBookById(1L));
    }

    @Test
    void getBookById_notFound() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bookService.getBookById(1L));
    }

    @Test
    void getAllBooks_byTitle() {
        when(bookRepository.findAllByTitleContainingIgnoreCase("Java")).thenReturn(List.of());
        when(bookMapper.toResponseList(any())).thenReturn(List.of());

        assertTrue(bookService.getAllBooks("Java").isEmpty());
    }

    @Test
    void getAllBooks_all() {
        when(bookRepository.findAll()).thenReturn(List.of());
        when(bookMapper.toResponseList(any())).thenReturn(List.of());

        assertTrue(bookService.getAllBooks(null).isEmpty());
    }

    @Test
    void getBooksCheaperThan_success() {
        when(bookRepository.findAllByPriceLessThanEqualOrderByPriceAsc(BigDecimal.TEN))
                .thenReturn(List.of());
        when(bookMapper.toResponseList(any())).thenReturn(List.of());

        assertTrue(bookService.getBooksCheaperThan(BigDecimal.TEN).isEmpty());
    }

    @Test
    void updateBook_success() {
        Book book = new Book();
        BookRequest request = new BookRequest("Java", BigDecimal.TEN, 300);
        BookResponse response = new BookResponse(1L, "Java", BigDecimal.TEN, 300, List.of());

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookMapper.toResponse(book)).thenReturn(response);

        assertEquals(response, bookService.updateBook(1L, request));
        verify(bookMapper).updateEntity(request, book);
    }

    @Test
    void updateBook_duplicate() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(new Book()));
        when(bookRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () ->
                bookService.updateBook(1L, new BookRequest("Java", BigDecimal.TEN, 300)));
    }

    @Test
    void updateBook_notFound() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                bookService.updateBook(1L, new BookRequest("Java", BigDecimal.TEN, 300)));
    }

    @Test
    void deleteBook_success() {
        Book book = new Book();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        bookService.deleteBook(1L);

        verify(bookRepository).delete(book);
    }

    @Test
    void deleteBook_notFound() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bookService.deleteBook(1L));
    }

    @Test
    void addAuthorToBook_success() {
        Book book = new Book();
        Author author = spy(new Author());

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(author));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(false);

        bookService.addAuthorToBook(1L, 2L);

        verify(author).addBook(book);
    }

    @Test
    void addAuthorToBook_bookNotFound() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
    }

    @Test
    void addAuthorToBook_authorNotFound() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(new Book()));
        when(authorRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
    }

    @Test
    void addAuthorToBook_duplicate() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(new Book()));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(new Author()));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
    }

    @Test
    void removeAuthorFromBook_success() {
        Author author = spy(new Author());
        Book book = new Book();
        AuthorBook authorBook = new AuthorBook();
        authorBook.setAuthor(author);
        authorBook.setBook(book);

        when(authorBookRepository.findByAuthorIdAndBookId(2L, 1L))
                .thenReturn(Optional.of(authorBook));

        bookService.removeAuthorFromBook(1L, 2L);

        verify(author).removeBook(book);
    }

    @Test
    void removeAuthorFromBook_notFound() {
        when(authorBookRepository.findByAuthorIdAndBookId(2L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> bookService.removeAuthorFromBook(1L, 2L));
    }
}
