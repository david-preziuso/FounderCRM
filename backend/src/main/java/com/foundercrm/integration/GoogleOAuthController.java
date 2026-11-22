package com.foundercrm.integration;

import com.foundercrm.security.WorkspaceContext;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/integrations/google")
public class GoogleOAuthController {

    private final GoogleOAuthService google;

    public GoogleOAuthController(GoogleOAuthService google) {
        this.google = google;
    }

    @GetMapping("/start")
    public Map<String, String> start(WorkspaceContext context, @RequestParam String provider) {
        return google.start(context, provider);
    }

    @GetMapping("/callback")
    public void callback(@RequestParam(required = false) String code,
                         @RequestParam(required = false) String state,
                         @RequestParam(required = false) String error,
                         HttpServletResponse response) throws IOException {
        google.callback(code, state, error, response);
    }
}
