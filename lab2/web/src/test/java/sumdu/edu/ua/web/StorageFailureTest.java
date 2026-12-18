package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ua.sumdu.frameworks.catalog.core.port.CatalogRepositoryPort;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** The repository bean is replaced with a mock; the services receive it through DI. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:storage-failure-test;DB_CLOSE_DELAY=-1",
                "catalog.admin.username=" + PageClient.ADMIN,
                "catalog.admin.password=" + PageClient.ADMIN_PASSWORD
        })
class StorageFailureTest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private CatalogRepositoryPort books;

    @Test
    void storageFailureIs500WithoutInternals() throws Exception {
        when(books.search(any(), any())).thenThrow(new DataAccessResourceFailureException("secret table name"));
        HttpResponse<String> r = PageClient.admin(port, "uk").get("/books");
        assertEquals(500, r.statusCode());
        assertTrue(r.body().contains("Внутрішня помилка сервера"), r.body());
        assertFalse(r.body().contains("secret"));
    }
}
