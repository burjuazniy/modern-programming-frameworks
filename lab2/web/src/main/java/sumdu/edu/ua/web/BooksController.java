package sumdu.edu.ua.web;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.sumdu.frameworks.catalog.core.model.Book;
import ua.sumdu.frameworks.catalog.core.model.PageRequest;
import ua.sumdu.frameworks.catalog.core.service.CatalogService;
import ua.sumdu.frameworks.catalog.core.service.CommentService;

@Controller
@RequestMapping("/books")
public class BooksController {

    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final CatalogProperties properties;
    private final MailService mail;

    public BooksController(CatalogService catalog, CommentService comments, CatalogProperties properties,
                           MailService mail) {
        this.catalog = catalog;
        this.comments = comments;
        this.properties = properties;
        this.mail = mail;
    }

    @GetMapping
    String list(@RequestParam(required = false) String q,
                @RequestParam(defaultValue = "1") int page,
                @RequestParam(required = false) Integer size,
                @RequestParam(defaultValue = "id") String sort,
                Model model) {
        int pageSize = size == null ? properties.defaultPageSize() : size;
        model.addAttribute("books", catalog.search(q, new PageRequest(page, pageSize, PageRequest.Sort.parse(sort))));
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        return "books";
    }

    @GetMapping("/{id}")
    String show(@PathVariable long id, Model model) {
        model.addAttribute("book", catalog.get(id));
        model.addAttribute("comments", comments.list(id));
        model.addAttribute("commentForm", new CommentForm());
        return "book";
    }

    @GetMapping("/add")
    String addForm(Model model) {
        model.addAttribute("bookForm", new BookForm());
        return "book-form";
    }

    @PostMapping("/add")
    String add(@Valid @ModelAttribute BookForm bookForm, BindingResult errors, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return "book-form";
        }
        Book b = catalog.add(bookForm.getTitle(), bookForm.getAuthor(), bookForm.getYear());
        log.info("Book created: id={}, title={}, author={}, year={}", b.id(), b.title(), b.author(), b.year());
        mail.sendNewBookEmail(b);
        redirect.addFlashAttribute("added", true);
        return "redirect:/books/" + b.id();
    }

    @GetMapping("/{id}/edit")
    String editForm(@PathVariable long id, Model model) {
        Book b = catalog.get(id);
        BookForm form = new BookForm();
        form.setTitle(b.title());
        form.setAuthor(b.author());
        form.setYear(b.year());
        model.addAttribute("bookForm", form);
        model.addAttribute("bookId", id);
        return "book-form";
    }

    @PostMapping("/{id}/edit")
    String edit(@PathVariable long id, @Valid @ModelAttribute BookForm bookForm, BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            model.addAttribute("bookId", id);
            return "book-form";
        }
        Book b = catalog.update(id, bookForm.getTitle(), bookForm.getAuthor(), bookForm.getYear());
        log.info("Book changed: id={}, title={}, author={}, year={}", b.id(), b.title(), b.author(), b.year());
        return "redirect:/books/" + id;
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes redirect) {
        Book b = catalog.delete(id);
        log.info("Book deleted with its comments: id={}, title={}", b.id(), b.title());
        redirect.addFlashAttribute("deleted", b.title());
        return "redirect:/books";
    }
}
