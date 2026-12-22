package com.scholarshipfinder.controller;

import com.scholarshipfinder.config.AppUser;
import com.scholarshipfinder.dto.ScholarshipResponse;
import com.scholarshipfinder.service.ScholarshipService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scholarships")
public class ScholarshipController {
    private final ScholarshipService service;

    public ScholarshipController(ScholarshipService service) {
        this.service = service;
    }

    @GetMapping
    public List<ScholarshipResponse> list(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) String level,
                                          @RequestParam(required = false) String course,
                                          @RequestParam(defaultValue = "false") boolean openOnly,
                                          @RequestParam(required = false) BigDecimal maxIncome,
                                          @RequestParam(required = false) String sort,
                                          @AuthenticationPrincipal AppUser user) {
        return service.search(q, level, course, openOnly, maxIncome, sort, user == null ? null : user.id());
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return service.publicStats();
    }

    @GetMapping("/{id}")
    public ScholarshipResponse one(@PathVariable Long id, @AuthenticationPrincipal AppUser user) {
        return service.get(id, user == null ? null : user.id());
    }
}
