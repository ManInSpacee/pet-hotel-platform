package ru.mirea.pethotel.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.pethotel.backend.domain.entity.Owner;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.OwnerRepository;

import java.util.List;

//import ru.mirea.project.repository.BookingRepository;

@Service
public class OwnerService {
    private final OwnerRepository ownerRepo;
    private final BookingRepository bookingRepo;

    private final AuditService audit;

    public OwnerService(OwnerRepository ownerRepo, BookingRepository bookingRepo, AuditService audit) {
        this.ownerRepo = ownerRepo;
        this.bookingRepo = bookingRepo;
        this.audit = audit;
    }

    public void validateLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new BusinessRuleException("Логин не может быть пустым");
        }
        if (!login.matches("\\p{L}{1,12}")) {
            throw new BusinessRuleException(
                    "Логин должен содержать только буквы без пробелов и быть не длиннее 12 символов");
        }
    }

    private String normalizeFullName(String fullName) {
        String name = fullName == null ? "" : fullName.replaceAll("\\p{Zs}+", " ").strip();
        if (name.length() > 50) {
            throw new BusinessRuleException("Имя, фамилия и отчество должны занимать до 50 символов");
        }
        if (!name.matches("\\p{L}+(?: \\p{L}+){1,2}")) {
            throw new BusinessRuleException("Укажите имя и фамилию буквами. Отчество можно добавить третьим словом");
        }
        return name;
    }

    private String normalizePhone(String phone) {
        String compact = phone == null ? "" : phone.replaceAll("[\\p{Zs}()\\-]", "");
        if (!compact.matches("\\+?[0-9]{11,20}")) {
            throw new BusinessRuleException("Телефон должен содержать от 11 до 20 цифр. Например, 8 999 123-45-67");
        }
        return compact.startsWith("+") ? compact.substring(1) : compact;
    }

    @Transactional
    public Owner create(String login, String fullName, String phone) {
        validateLogin(login);
        String name = normalizeFullName(fullName);
        String digits = normalizePhone(phone);
        if (ownerRepo.existsByLogin(login)) {
            throw new BusinessRuleException("Владелец с таким логином уже существует");
        }
        if (ownerRepo.existsByPhone(digits) || ownerRepo.existsByPhone("+" + digits)) {
            throw new BusinessRuleException("Владелец с таким телефоном уже существует");
        }
        Owner owner = new Owner(login, name, digits);
        var saved = ownerRepo.save(owner);
        audit.record("CREATE", "OWNER", saved.getId(), "Создан владелец питомца");
        return saved;
    }

    public Owner getById(Long ownerId) {
        return ownerRepo.findById(ownerId).orElseThrow(() -> new NotFoundException("Владелец не найден"));
    }

    public Owner getByPhone(String phone) {
        String digits = normalizePhone(phone);
        return ownerRepo.findByPhone(digits)
                .or(() -> ownerRepo.findByPhone("+" + digits))
                .orElseThrow(() -> new NotFoundException("Владелец не найден"));
    }

    public List<Owner> getAll() {
        return ownerRepo.findAll();
    }

    @Transactional
    public Owner update(Long ownerId, String newLogin, String newFullName, String newPhone) {
        validateLogin(newLogin);
        String name = normalizeFullName(newFullName);
        String digits = normalizePhone(newPhone);
        Owner owner = getById(ownerId);

        if (ownerRepo.existsByLoginAndIdNot(newLogin, ownerId)) {
            throw new BusinessRuleException("Владелец с таким логином уже существует");
        }
        if (ownerRepo.existsByPhoneAndIdNot(digits, ownerId) || ownerRepo.existsByPhoneAndIdNot("+" + digits, ownerId)) {
            throw new BusinessRuleException("Владелец с таким телефоном уже существует");
        }

        owner.setFullName(name);
        owner.setLogin(newLogin);
        owner.setPhone(digits);

        var saved = ownerRepo.save(owner);
        audit.record("UPDATE", "OWNER", ownerId, "Изменены данные владельца");
        return saved;
    }

    public void delete(Long ownerId) {
        getById(ownerId);
        if (!bookingRepo.findByPetOwnerId(ownerId).isEmpty()) {
            throw new BusinessRuleException("Невозможно удалить владельца с существующими бронированиями");
        }
        ownerRepo.deleteById(ownerId);
    }


}
