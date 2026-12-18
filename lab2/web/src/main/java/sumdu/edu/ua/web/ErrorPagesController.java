package sumdu.edu.ua.web;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/** Not limited to GET: a refused POST is forwarded to /403 and stays a POST. */
@Controller
public class ErrorPagesController {

    @RequestMapping("/403")
    ModelAndView forbidden() {
        return page(403);
    }

    @RequestMapping("/404")
    ModelAndView notFound() {
        return page(404);
    }

    static ModelAndView page(int status) {
        return new ModelAndView("error", Map.of("status", status), HttpStatusCode.valueOf(status));
    }
}
