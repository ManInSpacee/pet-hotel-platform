package ru.mirea.pethotel.backend.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.domain.enums.BookingStage;
import ru.mirea.pethotel.backend.dto.BookingCsvResponse;
import ru.mirea.pethotel.backend.dto.BookingCsvResponse.Mode;
import ru.mirea.pethotel.backend.dto.BookingCsvResponse.RowError;
import ru.mirea.pethotel.backend.dto.BookingFilter;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PushbackReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class BookingCsvService {
    private static final int MAX_ROWS = 5_000;
    private static final int EXPORT_PAGE_SIZE = 200;
    private static final String[] EXPORT_HEADERS = {
            "code", "petId", "enclosureId", "startDate", "endDate", "specialCare", "comment",
            "status", "stage", "totalPrice", "archived"
    };
    private static final Set<String> REQUIRED_HEADERS =
            Set.of("code", "petId", "enclosureId", "startDate", "endDate", "specialCare", "comment");
    private static final CSVFormat INPUT_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true)
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW).setMaxRows(MAX_ROWS + 1).get();
    private static final CSVFormat OUTPUT_FORMAT = CSVFormat.RFC4180.builder().setHeader(EXPORT_HEADERS).get();

    private final BookingService bookings;
    private final BookingRepository repository;
    private final TransactionTemplate itemTransaction;

    public BookingCsvService(BookingService bookings, BookingRepository repository, PlatformTransactionManager transactions) {
        this.bookings = bookings;
        this.repository = repository;
        itemTransaction = new TransactionTemplate(transactions);
        itemTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void validateExport(BookingFilter filter, Sort sort) {
        bookings.validatePage(filter, sort);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public void export(BookingFilter filter, Sort sort, OutputStream output) throws IOException {
        var writer = new OutputStreamWriter(output, StandardCharsets.UTF_8);
        var printer = new CSVPrinter(writer, OUTPUT_FORMAT);
        LocalDate today = LocalDate.now();
        var request = PageRequest.of(0, EXPORT_PAGE_SIZE, sort);
        while (true) {
            var page = bookings.getPage(filter, request, today);
            for (Booking booking : page) {
                printer.printRecord(booking.getCode(), booking.getPet().getId(), booking.getEnclosure().getId(),
                        booking.getStartDate(), booking.getEndDate(), booking.isSpecialCare(),
                        spreadsheetText(booking.getComment()), booking.getStatus(),
                        BookingStage.calculateStage(booking.getStatus(), today, booking.getStartDate(), booking.getEndDate()),
                        booking.getTotalPrice(), booking.isArchived());
            }
            if (!page.hasNext()) {
                break;
            }
            request = request.next();
        }
        printer.flush();
    }

    @Transactional(readOnly = true)
    public BookingCsvResponse preview(MultipartFile file, Mode mode) {
        ImportPlan plan = planImport(file, mode);
        return new BookingCsvResponse(plan.rows().size(), plan.errors().size(), 0, 0, plan.errors());
    }

    public BookingCsvResponse apply(MultipartFile file, Mode mode) {
        ImportPlan plan = planImport(file, mode);
        var errors = new ArrayList<>(plan.errors());
        int applied = 0;
        for (Row row : plan.rows()) {
            try {
                itemTransaction.executeWithoutResult(transaction -> writeRow(row, mode));
                applied++;
            } catch (BusinessRuleException | NotFoundException e) {
                errors.add(new RowError(row.number(), e.getMessage()));
            } catch (OptimisticLockingFailureException e) {
                errors.add(new RowError(row.number(), "Бронирование изменилось. Повторите проверку импорта"));
            }
        }
        errors.sort(Comparator.comparingLong(RowError::row));
        return new BookingCsvResponse(applied, errors.size(), mode == Mode.CREATE_ONLY ? applied : 0,
                mode == Mode.UPDATE_BY_CODE ? applied : 0, errors);
    }

    private ImportPlan planImport(MultipartFile file, Mode mode) {
        var accepted = new ArrayList<Row>();
        var errors = new ArrayList<RowError>();
        for (CSVRecord record : read(file)) {
            long number = record.getRecordNumber() + 1;
            try {
                Row row = parse(record, number, mode);
                if (mode == Mode.UPDATE_BY_CODE && accepted.stream().anyMatch(other -> other.code().equals(row.code()))) {
                    throw new BusinessRuleException("Код уже используется в другой строке файла");
                }
                if (accepted.stream().anyMatch(other -> overlaps(row, other))) {
                    throw new BusinessRuleException("Даты пересекаются с другой строкой файла для этого вольера");
                }
                validateAgainstDatabase(row, mode);
                accepted.add(row);
            } catch (BusinessRuleException | NotFoundException e) {
                errors.add(new RowError(number, e.getMessage()));
            }
        }
        return new ImportPlan(accepted, errors);
    }

    private List<CSVRecord> read(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessRuleException("Файл CSV пуст");
        }
        var utf8 = StandardCharsets.UTF_8.newDecoder();
        try (var reader = new PushbackReader(new InputStreamReader(file.getInputStream(), utf8))) {
            int first = reader.read();
            if (first != -1 && first != '\ufeff') {
                reader.unread(first);
            }
            try (CSVParser parser = INPUT_FORMAT.parse(reader)) {
                if (!parser.getHeaderMap().keySet().containsAll(REQUIRED_HEADERS)) {
                    throw new BusinessRuleException("В CSV нужны заголовки: code,petId,enclosureId,startDate,endDate,specialCare,comment");
                }
                var records = parser.getRecords();
                if (records.isEmpty() || records.size() > MAX_ROWS) {
                    throw new BusinessRuleException("В CSV должна быть от 1 до " + MAX_ROWS + " строк с данными");
                }
                return records;
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            throw new BusinessRuleException("Не удалось прочитать CSV. Проверьте UTF-8, заголовки и кавычки");
        }
    }

    private Row parse(CSVRecord record, long number, Mode mode) {
        if (!record.isConsistent()) {
            throw new BusinessRuleException("Количество значений не совпадает с заголовком");
        }
        String code = record.get("code").strip();
        if (mode == Mode.CREATE_ONLY && !code.isEmpty()) {
            throw new BusinessRuleException("При создании оставьте code пустым: код присваивается автоматически");
        }
        if (mode == Mode.UPDATE_BY_CODE && (code.isEmpty() || code.length() > 20)) {
            throw new BusinessRuleException("При обновлении укажите существующий code длиной до 20 символов");
        }
        long petId = readId(record, "petId");
        long enclosureId = readId(record, "enclosureId");
        LocalDate start = readDate(record, "startDate");
        LocalDate end = readDate(record, "endDate");
        String care = record.get("specialCare").strip();
        if (!care.equalsIgnoreCase("true") && !care.equalsIgnoreCase("false")) {
            throw new BusinessRuleException("specialCare должно быть true или false");
        }
        String comment = readSpreadsheetText(record.get("comment"));
        if (comment.length() > 500) {
            throw new BusinessRuleException("Максимальная длина comment — 500 символов");
        }
        return new Row(number, code, petId, enclosureId, start, end, Boolean.parseBoolean(care),
                comment.isEmpty() ? null : comment);
    }

    private long readId(CSVRecord record, String field) {
        try {
            long value = Long.parseLong(record.get(field).strip());
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // The same validation error applies to all invalid IDs.
        }
        throw new BusinessRuleException(field + " должно быть положительным целым числом");
    }

    private LocalDate readDate(CSVRecord record, String field) {
        try {
            return LocalDate.parse(record.get(field).strip());
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException(field + " должно быть датой в формате YYYY-MM-DD");
        }
    }

    private void validateAgainstDatabase(Row row, Mode mode) {
        if (mode == Mode.CREATE_ONLY) {
            bookings.validateImportCreation(row.petId(), row.enclosureId(), row.start(), row.end(), row.specialCare());
        } else {
            Booking booking = findForUpdate(row);
            bookings.validateImportUpdate(booking, row.enclosureId(), row.start(), row.end(), row.specialCare());
        }
    }

    private void writeRow(Row row, Mode mode) {
        if (mode == Mode.CREATE_ONLY) {
            bookings.create(row.petId(), row.enclosureId(), row.start(), row.end(), row.specialCare(), row.comment());
        } else {
            Booking booking = findForUpdate(row);
            bookings.update(booking.getId(), row.enclosureId(), row.start(), row.end(), row.specialCare(),
                    row.comment(), booking.getVersion());
        }
    }

    private Booking findForUpdate(Row row) {
        Booking booking = repository.findByCode(row.code())
                .orElseThrow(() -> new NotFoundException("Бронирование с указанным кодом не найдено"));
        if (booking.getPet().getId().longValue() != row.petId()) {
            throw new BusinessRuleException("Нельзя заменять питомца при обновлении бронирования");
        }
        return booking;
    }

    private boolean overlaps(Row first, Row second) {
        return first.enclosureId() == second.enclosureId()
                && !first.start().isAfter(second.end()) && !second.start().isAfter(first.end());
    }

    private String spreadsheetText(String text) {
        return text != null && needsSpreadsheetEscape(text) ? "'" + text : text;
    }

    private String readSpreadsheetText(String text) {
        return text.startsWith("'") && needsSpreadsheetEscape(text.substring(1)) ? text.substring(1) : text;
    }

    private boolean needsSpreadsheetEscape(String text) {
        if (text.startsWith("'") || text.startsWith("\t") || text.startsWith("\r") || text.startsWith("\n")) {
            return true;
        }
        String trimmed = text.stripLeading();
        return !trimmed.isEmpty() && "=+-@＝＋－＠".indexOf(trimmed.charAt(0)) >= 0;
    }

    private record Row(long number, String code, long petId, long enclosureId, LocalDate start, LocalDate end,
                       boolean specialCare, String comment) {
    }

    private record ImportPlan(List<Row> rows, List<RowError> errors) {
    }
}
