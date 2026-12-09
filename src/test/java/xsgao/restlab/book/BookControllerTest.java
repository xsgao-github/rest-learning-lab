package xsgao.restlab.book;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import xsgao.restlab.web.DuplicateIsbnException;
import xsgao.restlab.web.ResourceNotFoundException;
import xsgao.restlab.web.UnknownAuthorException;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookController.class)
class BookControllerTest {

    private static final BookResponse EFFECTIVE_JAVA =
            new BookResponse(1L, "978-0134685991", "Effective Java", 1L, "/api/authors/1", 2018, true);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookService bookService;

    @Test
    void listReturnsBooks() throws Exception {
        when(bookService.list()).thenReturn(List.of(EFFECTIVE_JAVA));

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Effective Java"))
                .andExpect(jsonPath("$[0].authorUrl").value("/api/authors/1"));
    }

    @Test
    void getReturnsBook() throws Exception {
        when(bookService.get(1L)).thenReturn(EFFECTIVE_JAVA);

        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("978-0134685991"))
                .andExpect(jsonPath("$.authorId").value(1));
    }

    @Test
    void getUnknownReturnsProblemDetail404() throws Exception {
        when(bookService.get(99L))
                .thenThrow(new ResourceNotFoundException("Book 99 was not found"));

        mockMvc.perform(get("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.type").value("https://restlab.local/problems/not-found"))
                .andExpect(jsonPath("$.instance").value("/api/books/99"));
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        when(bookService.create(any(BookRequest.class))).thenReturn(EFFECTIVE_JAVA);

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"978-0134685991","title":"Effective Java","authorId":1,"publishedYear":2018}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/books/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"","title":"","publishedYear":900}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"));
    }

    @Test
    void createWithUnknownAuthorReturns400() throws Exception {
        when(bookService.create(any(BookRequest.class)))
                .thenThrow(new UnknownAuthorException("Author 99 was not found"));

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"978-0134685991","title":"Effective Java","authorId":99,"publishedYear":2018}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Unknown author"));
    }

    @Test
    void createWithDuplicateIsbnReturns409() throws Exception {
        when(bookService.create(any(BookRequest.class)))
                .thenThrow(new DuplicateIsbnException("A book with ISBN 978-0134685991 already exists"));

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"978-0134685991","title":"Effective Java","authorId":1,"publishedYear":2018}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Duplicate ISBN"))
                .andExpect(jsonPath("$.type").value("https://restlab.local/problems/conflict"));
    }

    @Test
    void replaceReturnsUpdatedBook() throws Exception {
        BookResponse updated = new BookResponse(1L, "978-0134685991", "Effective Java 3rd", 1L, "/api/authors/1", 2018, true);
        when(bookService.replace(eq(1L), any(BookRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/books/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"978-0134685991","title":"Effective Java 3rd","authorId":1,"publishedYear":2018}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Effective Java 3rd"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/books/1"))
                .andExpect(status().isNoContent());
    }
}
