package sumdu.edu.ua.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;

/**
 * The editable fields of a Book. The core record cannot back a form: it is immutable and refuses the blank
 * or missing values that a form has to hold until the user corrects them.
 */
public class BookForm {

    @NotBlank
    @Size(max = CatalogService.MAX_TITLE)
    private String title;

    @NotBlank
    @Size(max = CatalogService.MAX_AUTHOR)
    private String author;

    @NotNull
    @Min(CatalogService.MIN_YEAR)
    @Max(CatalogService.MAX_YEAR)
    private Integer year;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }
}
