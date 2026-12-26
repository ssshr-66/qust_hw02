package edu.qust.campusjobs;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class SpaController {
    @RequestMapping({
            "/login",
            "/register",
            "/jobs",
            "/jobs/{id}",
            "/my/applications",
            "/applications/{id}",
            "/admin/jobs",
            "/admin/jobs/new",
            "/admin/jobs/{id}/edit",
            "/admin/applications",
            "/admin/feedback"
    })
    public String forwardToFrontend() {
        return "forward:/index.html";
    }
}
