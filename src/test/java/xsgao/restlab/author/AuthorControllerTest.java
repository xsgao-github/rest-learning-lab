package xsgao.restlab.author;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import xsgao.restlab.book.BookResponse;
import xsgao.restlab.web.AuthorHasBooksException;
import xsgao.restlab.web.ResourceNotFoundException;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthorController.class)
class AuthorControllerTest {

    private static final AuthorResponse BLOCH = new AuthorResponse(1L, "Joshua Bloch");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthorService authorService;

    @Test
    void listReturnsAuthors() throws Exception {
        when(authorService.list()).thenReturn(List.of(BLOCH));

        mockMvc.perform(get("/api/authors"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Joshua Bloch"));
    }

    @Test
    void getReturnsAuthor() throws Exception {
        when(authorService.get(1L)).thenReturn(BLOCH);

        mockMvc.perform(get("/api/authors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Joshua Bloch"));
    }

    @Test
    void getUnknownReturnsProblemDetail404() throws Exception {
        when(authorService.get(99L))
                .thenThrow(new ResourceNotFoundException("Author 99 was not found"));

        mockMvc.perform(get("/api/authors/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        when(authorService.create(any(AuthorRequest.class))).thenReturn(BLOCH);

        mockMvc.perform(post("/api/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Joshua Bloch"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/authors/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createWithBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/authors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"));
    }

    @Test
    void replaceReturnsUpdatedAuthor() throws Exception {
        AuthorResponse updated = new AuthorResponse(1L, "Joshua J. Bloch");
        when(authorService.replace(eq(1L), any(AuthorRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/authors/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Joshua J. Bloch"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Joshua J. Bloch"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/authors/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteWithBooksReturns409() throws Exception {
        doThrow(new AuthorHasBooksException("Author 1 still has books"))
                .when(authorService).delete(1L);

        mockMvc.perform(delete("/api/authors/1"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Author has books"));
    }

    @Test
    void listBooksReturnsOnlyThatAuthorsBooks() throws Exception {
        BookResponse book = new BookResponse(1L, "978-0134685991", "Effective Java", 1L,
                "/api/authors/1", 2018, true);
        when(authorService.listBooks(1L)).thenReturn(List.of(book));

        mockMvc.perform(get("/api/authors/1/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Effective Java"))
                .andExpect(jsonPath("$[0].authorId").value(1));
    }
}
