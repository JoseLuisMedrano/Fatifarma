package com.farmacia.fatifarma.frontend;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {

    // Reenvía al index.html solo las rutas "de pantalla" de React (sin extensión y fuera de /api).
    @GetMapping(value = {
        "/{path:^(?!api$)[^\\.]*$}",
        "/{path:^(?!api$)[^\\.]*$}/{sub:[^\\.]*}",
        "/{path:^(?!api$)[^\\.]*$}/{sub:[^\\.]*}/{sub2:[^\\.]*}"
    })
    public String index() {
        return "forward:/index.html";
    }
}