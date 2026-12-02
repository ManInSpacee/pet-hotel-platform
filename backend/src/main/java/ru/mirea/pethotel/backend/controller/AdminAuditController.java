package ru.mirea.pethotel.backend.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.pethotel.backend.dto.AuditEventResponse;
import ru.mirea.pethotel.backend.service.AuditService;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {
    private final AuditService audit;

    public AdminAuditController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    public Page<AuditEventResponse> getPage(@RequestParam(required = false) String search,
                                           @RequestParam(required = false) UUID correlationId,
                                           @PageableDefault(size = 20) Pageable pageable) {
        return audit.getPage(search, correlationId, pageable);
    }
}
