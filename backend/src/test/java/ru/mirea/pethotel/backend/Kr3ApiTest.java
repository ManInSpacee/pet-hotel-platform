package ru.mirea.pethotel.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.servlet.http.Cookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.pethotel.backend.domain.entity.Enclosure;
import ru.mirea.pethotel.backend.domain.entity.Owner;
import ru.mirea.pethotel.backend.domain.entity.Pet;
import ru.mirea.pethotel.backend.domain.entity.UserAccount;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.domain.enums.Species;
import ru.mirea.pethotel.backend.domain.enums.UserRole;
import ru.mirea.pethotel.backend.repository.EnclosureRepository;
import ru.mirea.pethotel.backend.repository.OwnerRepository;
import ru.mirea.pethotel.backend.repository.PetRepository;
import ru.mirea.pethotel.backend.repository.UserAccountRepository;
import ru.mirea.pethotel.backend.security.JwtService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Kr3ApiTest {
    private static final String PASSWORD = "Integration-Only1!";
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder passwords;
    @Autowired UserAccountRepository users;
    @Autowired OwnerRepository owners;
    @Autowired PetRepository pets;
    @Autowired EnclosureRepository enclosures;

    private String suffix;
    private String adminName;
    private String manager;
    private String viewer;
    private String admin;

    @BeforeEach
    void createUsers() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        adminName = createUser(UserRole.ADMIN);
        admin = jwt.generateToken(adminName);
        manager = jwt.generateToken(createUser(UserRole.MANAGER));
        viewer = jwt.generateToken(createUser(UserRole.VIEWER));
    }

    @Test
    void notesKeepTheAuthorAndAuditCorrelatesWithTheRequest() throws Exception {
        JsonNode booking = createBooking(fixture(), "notes-" + suffix);
        String notesPath = "/api/bookings/" + booking.get("id").asText() + "/notes";
        String correlationId = UUID.randomUUID().toString();
        String body = """
                {"body":"Дать лекарство","pinned":false}
                """;
        assertEquals(403, request("POST", notesPath, viewer, body).getStatus());
        var created = mvc.perform(post(notesPath).contentType("application/json").content(body)
                .header("Authorization", "Bearer " + manager).header("X-Correlation-ID", correlationId))
                .andReturn().getResponse();
        var note = read(created, 201);
        var notePath = notesPath + "/" + note.get("id").asText();
        assertEquals(correlationId, created.getHeader("X-Correlation-ID"));

        var edited = read(request("PUT", notePath, admin, """
                {"body":"Дать лекарство утром","pinned":true}
                """), 200);
        assertEquals(note.get("authorId"), edited.get("authorId"));
        assertTrue(edited.get("pinned").asBoolean());
        assertEquals(edited.get("id"), read(request("GET", notesPath, viewer, null), 200).get(0).get("id"));

        String auditPath = "/api/admin/audit?correlationId=" + correlationId + "&sort=occurredAt,desc";
        assertEquals(403, request("GET", auditPath, manager, null).getStatus());
        JsonNode page = read(request("GET", auditPath, admin, null), 200);
        assertEquals(1, page.get("page").get("totalElements").asInt());
        assertEquals("BOOKING_NOTE", page.get("content").get(0).get("entityType").asText());
        assertEquals(note.get("id"), page.get("content").get(0).get("entityId"));

        assertEquals(403, request("DELETE", notePath, viewer, null).getStatus());
        assertEquals(204, request("DELETE", notePath, admin, null).getStatus());
        assertEquals(404, request("GET", notePath, viewer, null).getStatus());
    }

    @Test
    void bulkUsesBusinessRulesAndReportsEachId() throws Exception {
        JsonNode booking = createBooking(fixture(), "bulk-" + suffix);
        String id = booking.get("id").asText();
        String absentId = UUID.randomUUID().toString();
        String input = """
                {"ids":["%s","%s"],"operation":"ADD_TAG","tag":"витамины"}
                """.formatted(id, absentId);
        assertEquals(403, request("POST", "/api/bookings/bulk", viewer, input).getStatus());
        JsonNode result = read(request("POST", "/api/bookings/bulk", manager, input), 200);
        assertEquals(id, result.get("successful").get(0).asText());
        assertEquals(404, result.get("errors").get(0).get("status").asInt());
        assertEquals("витамины", read(request("GET", "/api/bookings/" + id, admin, null), 200)
                .get("tags").get(0).asText());

        result = bulk(id, "ARCHIVE", "");
        assertEquals(400, result.get("errors").get(0).get("status").asInt());
        assertEquals("Перед архивированием завершите или отмените бронирование",
                result.get("errors").get(0).get("message").asText());
        assertEquals(1, bulk(id, "CHANGE_STATUS", ",\"status\":\"CANCELLED\"").get("successful").size());
        assertEquals(1, bulk(id, "ARCHIVE", "").get("successful").size());
        assertEquals(1, bulk(id, "RESTORE", "").get("successful").size());
    }

    @Test
    void csvPreviewDoesNotWriteAndExportUsesSameFiltersAsList() throws Exception {
        Fixture fixture = fixture();
        String comment = "kr3csv-" + suffix;
        String valid = csvHeader() + csvRow("", fixture, comment)
                + csvRow("", new Fixture(-1, fixture.enclosureId()), "invalid")
                + csvRow("", fixture, "overlapping");
        JsonNode preview = read(multipart("preview", "CREATE_ONLY", valid), 200);
        assertEquals(1, preview.get("validRows").asInt());
        assertEquals(2, preview.get("invalidRows").asInt());
        assertEquals(3, preview.get("errors").get(0).get("row").asInt());
        assertEquals(4, preview.get("errors").get(1).get("row").asInt());
        String query = "?search=" + comment + "&specialCare=true";
        assertEquals(0, read(request("GET", "/api/bookings" + query, viewer, null), 200)
                .get("page").get("totalElements").asInt());

        JsonNode applied = read(multipart("apply", "CREATE_ONLY", valid), 200);
        assertEquals(1, applied.get("created").asInt());
        JsonNode list = read(request("GET", "/api/bookings" + query, viewer, null), 200);
        assertEquals(1, list.get("page").get("totalElements").asInt());
        JsonNode booking = list.get("content").get(0);
        String code = booking.get("code").asText();
        String update = csvHeader() + csvRow(code, fixture, comment + ", updated");
        assertEquals(1, read(multipart("preview", "UPDATE_BY_CODE", update), 200).get("validRows").asInt());
        assertEquals(1, read(multipart("apply", "UPDATE_BY_CODE", update), 200).get("updated").asInt());
        String otherCode = createBooking(fixture(), comment + "-another").get("code").asText();
        var exported = request("GET", "/api/bookings/export" + query + "&size=1", viewer, null);
        assertEquals(200, exported.getStatus(), body(exported));
        assertTrue(body(exported).contains(code));
        assertTrue(body(exported).contains(otherCode));
        assertTrue(body(exported).contains("\"" + comment + ", updated\""));
        assertFalse(body(exported).contains("invalid"));
    }

    @Test
    void analyticsFilterAndLoginAuditUseTheMvcSecurityPipeline() throws Exception {
        String comment = "kr3stage-" + suffix;
        JsonNode booking = createBooking(fixture(), comment);
        String id = booking.get("id").asText();
        assertEquals(1, bulk(id, "CHANGE_STATUS", ",\"status\":\"ACCEPTED\"").get("successful").size());
        var filtered = read(request("GET",
                "/api/bookings?search=" + comment + "&stage=UPCOMING&sort=totalPrice,desc&size=1", viewer, null), 200);
        assertEquals(1, filtered.get("page").get("totalElements").asInt());
        assertEquals("UPCOMING", filtered.get("content").get(0).get("stage").asText());
        var capped = read(request("GET", "/api/bookings?size=1000&search=" + comment, viewer, null), 200);
        assertEquals(100, capped.get("page").get("size").asInt());

        JsonNode summary = read(request("GET", "/api/analytics/summary", viewer, null), 200);
        assertTrue(summary.get("byStage").get("UPCOMING").asLong() >= 1);
        assertTrue(summary.get("byStatus").get("ACCEPTED").asLong() >= 1);
        assertEquals(summary.get("total").asLong(), summary.get("active").asLong() + summary.get("archived").asLong());
        assertTrue(summary.get("averagePrice").decimalValue().signum() > 0);

        var csrfResponse = request("GET", "/api/auth/csrf", null, null);
        JsonNode csrf = read(csrfResponse, 200);
        Cookie cookie = csrfResponse.getCookie("XSRF-TOKEN");
        assertNotNull(cookie);
        String correlationId = UUID.randomUUID().toString();
        var login = mvc.perform(post("/api/auth/login").servletPath("/api/auth/login").contentType("application/json")
                .header("X-Correlation-ID", correlationId).cookie(cookie)
                .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                .content("""
                        {"username":"%s","password":"%s"}
                        """.formatted(adminName, PASSWORD))).andReturn().getResponse();
        assertFalse(read(login, 200).get("accessToken").asText().isBlank());
        var audit = read(request("GET", "/api/admin/audit?search=LOGIN&correlationId=" + correlationId, admin, null), 200);
        assertEquals(adminName, audit.get("content").get(0).get("actorUsername").asText());

        assertEquals(200, request("GET", "/actuator/health", null, null).getStatus());
        assertTrue(read(request("GET", "/v3/api-docs", null, null), 200).get("paths").has("/api/bookings/bulk"));
    }

    @Test
    void ownerFormAcceptsShortNamesAndFormattedPhones() throws Exception {
        String login = "form" + suffix.replaceAll("[0-9]", "a");
        String digits = "8999" + ThreadLocalRandom.current().nextInt(1_000_000, 10_000_000);
        String formatted = "8 (999) " + digits.substring(4, 7) + "-" + digits.substring(7, 9) + "-" + digits.substring(9);
        String input = """
                {"login":"%s","fullName":"Ия Ли","phone":"%s"}
                """.formatted(login, formatted);

        JsonNode owner = read(request("POST", "/api/owners", manager, input), 201);
        assertEquals("Ия Ли", owner.get("fullName").asText());
        assertEquals(digits, owner.get("phone").asText());
        var invalid = request("POST", "/api/owners", manager, input.replace(formatted, "123"));
        assertEquals(400, invalid.getStatus(), body(invalid));
        assertTrue(body(invalid).contains("Телефон"));
    }

    @Test
    void availabilityExcludesOccupiedAndDisabledEnclosures() throws Exception {
        Fixture booked = fixture();
        Fixture vacant = fixture();
        Fixture disabled = fixture();
        createBooking(booked, "availability-" + suffix);
        assertEquals(200, request("PATCH", "/api/enclosures/" + disabled.enclosureId() + "/active", admin,
                """
                {"active":false}
                """).getStatus());

        var options = read(request("GET", "/api/enclosures/available?petId=" + booked.petId()
                + "&startDate=" + start() + "&endDate=" + start().plusDays(3), manager, null), 200);
        var ids = new ArrayList<Long>();
        for (JsonNode option : options) {
            ids.add(option.get("id").asLong());
        }
        assertTrue(ids.contains(vacant.enclosureId()));
        assertFalse(ids.contains(booked.enclosureId()));
        assertFalse(ids.contains(disabled.enclosureId()));
    }

    private String createUser(UserRole role) {
        String username = role.name().toLowerCase(java.util.Locale.ROOT) + suffix;
        users.save(new UserAccount(username, passwords.encode(PASSWORD), role, true, false));
        return username;
    }

    private Fixture fixture() {
        var random = ThreadLocalRandom.current();
        String login = "owner" + UUID.randomUUID().toString().substring(0, 7);
        String phone = "+7" + random.nextLong(1_000_000_000L, 10_000_000_000L);
        var owner = owners.save(new Owner(login, "Тестовый Владелец", phone));
        var pet = pets.save(new Pet(owner, Species.CAT.name(), Species.CAT, EnclosureSize.SMALL));
        var enclosure = enclosures.save(new Enclosure(random.nextInt(10_000, Integer.MAX_VALUE), EnclosureSize.SMALL));
        return new Fixture(pet.getId(), enclosure.getId());
    }

    private JsonNode createBooking(Fixture fixture, String comment) throws Exception {
        return read(request("POST", "/api/bookings", manager, """
                {"petId":%d,"enclosureId":%d,"startDate":"%s","endDate":"%s","specialCare":true,"comment":"%s"}
                """.formatted(fixture.petId(), fixture.enclosureId(), start(), start().plusDays(3), comment)), 201);
    }

    private LocalDate start() {
        return LocalDate.now().plusDays(45);
    }

    private JsonNode bulk(String id, String operation, String options) throws Exception {
        return read(request("POST", "/api/bookings/bulk", manager,
                "{\"ids\":[\"%s\"],\"operation\":\"%s\"%s}".formatted(id, operation, options)), 200);
    }

    private String csvHeader() {
        return "code,petId,enclosureId,startDate,endDate,specialCare,comment\r\n";
    }

    private String csvRow(String code, Fixture fixture, String comment) {
        return "%s,%d,%d,%s,%s,true,\"%s\"\r\n".formatted(code, fixture.petId(), fixture.enclosureId(),
                start(), start().plusDays(3), comment);
    }

    private MockHttpServletResponse multipart(String operation, String mode, String csv) throws Exception {
        var file = new MockMultipartFile("file", "bookings.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/bookings/import/" + operation).file(file).param("mode", mode)
                        .header("Authorization", "Bearer " + manager)).andReturn().getResponse();
    }

    private MockHttpServletResponse request(String method, String path, String token, String body) throws Exception {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(HttpMethod.valueOf(method), path).servletPath(path.split("\\?", 2)[0]);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType("application/json").content(body);
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private String body(MockHttpServletResponse response) {
        return new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private JsonNode read(MockHttpServletResponse response, int status) throws Exception {
        assertEquals(status, response.getStatus(), body(response));
        return json.readTree(body(response));
    }

    private record Fixture(long petId, long enclosureId) {
    }
}
