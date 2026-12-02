package ru.mirea.pethotel.backend.service;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mirea.pethotel.backend.dto.BookingBulkRequest;
import ru.mirea.pethotel.backend.dto.BookingBulkResponse;
import ru.mirea.pethotel.backend.dto.BookingBulkResponse.Failure;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.UUID;

@Service
public class BookingBulkService {
    private final BookingService bookings;
    private final TransactionTemplate itemTransaction;

    public BookingBulkService(BookingService bookings, PlatformTransactionManager transactions) {
        this.bookings = bookings;
        itemTransaction = new TransactionTemplate(transactions);
        itemTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public BookingBulkResponse apply(BookingBulkRequest request) {
        validate(request);
        var successful = new ArrayList<UUID>();
        var errors = new ArrayList<Failure>();
        for (UUID id : new LinkedHashSet<>(request.ids())) {
            try {
                itemTransaction.executeWithoutResult(transaction -> applyToBooking(id, request));
                successful.add(id);
            } catch (NotFoundException e) {
                errors.add(new Failure(id, 404, e.getMessage()));
            } catch (BusinessRuleException e) {
                errors.add(new Failure(id, 400, e.getMessage()));
            } catch (OptimisticLockingFailureException e) {
                errors.add(new Failure(id, 409, "Бронирование изменилось. Повторите операцию"));
            }
        }
        return new BookingBulkResponse(successful, errors);
    }

    private void validate(BookingBulkRequest request) {
        if (request.operation() == BookingBulkRequest.Operation.CHANGE_STATUS && request.status() == null) {
            throw new BusinessRuleException("Укажите новый статус");
        }
        if ((request.operation() == BookingBulkRequest.Operation.ADD_TAG
                || request.operation() == BookingBulkRequest.Operation.REMOVE_TAG)
                && (request.tag() == null || request.tag().isBlank())) {
            throw new BusinessRuleException("Укажите тег");
        }
    }

    private void applyToBooking(UUID id, BookingBulkRequest request) {
        switch (request.operation()) {
            case ARCHIVE -> bookings.archive(id);
            case RESTORE -> bookings.restore(id);
            case CHANGE_STATUS -> {
                var booking = bookings.getById(id);
                bookings.changeStatus(id, request.status(), booking.getVersion());
            }
            case ADD_TAG, REMOVE_TAG -> {
                var booking = bookings.getById(id);
                var tags = new HashSet<>(booking.getTags());
                if (request.operation() == BookingBulkRequest.Operation.ADD_TAG) {
                    tags.add(request.tag().strip());
                } else {
                    tags.remove(request.tag().strip());
                }
                bookings.updateTags(id, tags, booking.getVersion());
            }
        }
    }
}
