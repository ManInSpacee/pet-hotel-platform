package ru.mirea.pethotel.backend.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import ru.mirea.pethotel.backend.domain.entity.AuditEvent;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.dto.AuditEventResponse;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.filter.CorrelationIdFilter;
import ru.mirea.pethotel.backend.repository.AuditEventRepository;
import ru.mirea.pethotel.backend.security.AccountUserDetails;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class AuditService {
    private static final Set<String> SORT_FIELDS =
            Set.of("occurredAt", "actorUsername", "eventType", "entityType", "entityId");
    private final AuditEventRepository events;

    public AuditService(AuditEventRepository events) {
        this.events = events;
    }

    public void record(String eventType, String entityType, Object entityId, String description) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountUserDetails actor) {
            save(actor.getId(), actor.getUsername(), eventType, entityType, entityId, description);
        } else {
            save(null, null, eventType, entityType, entityId, description);
        }
    }

    public void recordLogin(UserAccount actor) {
        save(actor.getId(), actor.getUsername(), "LOGIN", "USER", actor.getId(), "Вход в систему");
    }

    public Page<AuditEventResponse> getPage(String search, UUID correlationId, Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new BusinessRuleException("Недопустимое поле сортировки аудита: " + order.getProperty());
            }
        }
        Sort sort = pageable.getSortOr(Sort.by(Sort.Direction.DESC, "occurredAt")).and(Sort.by("id"));
        var page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        String term = Objects.toString(search, "").strip().toLowerCase(Locale.ROOT);
        String pattern = "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return events.search(pattern, correlationId != null, correlationId, page).map(AuditEventResponse::from);
    }

    private void save(UUID actorId, String username, String eventType, String entityType, Object entityId,
                      String description) {
        var attributes = RequestContextHolder.getRequestAttributes();
        UUID correlationId = null;
        if (attributes instanceof ServletRequestAttributes servlet) {
            correlationId = (UUID) servlet.getRequest().getAttribute(CorrelationIdFilter.ATTRIBUTE);
        }
        events.save(new AuditEvent(actorId, username, eventType, entityType, Objects.toString(entityId, null),
                description, correlationId == null ? UUID.randomUUID() : correlationId));
    }
}
