package sumdu.edu.ua.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InfoController {

    private final AppInfoService service;

    public InfoController(AppInfoService service) {
        this.service = service;
    }

    @GetMapping("/info")
    AppInfoService.AppInfo info() {
        return service.info();
    }
}
