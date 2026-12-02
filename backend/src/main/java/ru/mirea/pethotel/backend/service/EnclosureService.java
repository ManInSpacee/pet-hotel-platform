package ru.mirea.pethotel.backend.service;

//import ru.mirea.project.exception.BusinessRuleException;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import ru.mirea.pethotel.backend.domain.entity.Enclosure;
import ru.mirea.pethotel.backend.domain.enums.EnclosureSize;
import ru.mirea.pethotel.backend.error.BusinessRuleException;
import ru.mirea.pethotel.backend.error.NotFoundException;
import ru.mirea.pethotel.backend.repository.BookingRepository;
import ru.mirea.pethotel.backend.repository.EnclosureRepository;
//import ru.mirea.project.repository.BookingRepository;
//import ru.mirea.project.repository.EnclosureRepository;

import java.util.List;
import java.util.Optional;

@Service
public class EnclosureService {

    private final BookingRepository bookingRepo;
    private final EnclosureRepository enclosureRepo;

    private final AuditService audit;

    public EnclosureService(BookingRepository bookingRepo, EnclosureRepository enclosureRepo, AuditService audit) {
        this.bookingRepo = bookingRepo;
        this.enclosureRepo = enclosureRepo;
        this.audit = audit;
    }

    private void validateData(int enclosureNumber, EnclosureSize size) {
        if (enclosureNumber <= 0) {
            throw new BusinessRuleException("Номер вольера должен быть положительным числом");
        }
        if (size == null) {
            throw new BusinessRuleException("Размер вольера не может быть пустым");
        }
    }

    @Transactional
    public Enclosure create(int number, EnclosureSize size) {
        validateData(number, size);
        if (enclosureRepo.findByNumber(number).isPresent()) {
            throw new BusinessRuleException("Вольер с номером " + number + " уже существует");
        }

        var saved = enclosureRepo.save(new Enclosure(number, size));
        audit.record("CREATE", "ENCLOSURE", saved.getId(), "Создан вольер");
        return saved;
    }

    @Transactional
    public Enclosure update(Long enclosureId, int newNumber, EnclosureSize newSize) {
        validateData(newNumber, newSize);
        Enclosure enclosure = enclosureRepo.findById(enclosureId).orElseThrow(() -> new NotFoundException("Вольер с id " + enclosureId + " не найден"));
        Optional<Enclosure> sameNumber = enclosureRepo.findByNumber(newNumber);
        if (sameNumber.isPresent() && !sameNumber.get().getId().equals(enclosureId)) {
            throw new BusinessRuleException("Указанный номер " + newNumber + " уже используется");
        }

        enclosure.setNumber(newNumber);
        enclosure.setSize(newSize);


        var saved = enclosureRepo.save(enclosure);
        audit.record("UPDATE", "ENCLOSURE", enclosureId, "Изменён вольер");
        return saved;
    }

    @Transactional
    public Enclosure changeActivity(Long id, Boolean active) {
        Enclosure enclosure = getById(id);
        enclosure.setActive(active);
        var saved = enclosureRepo.save(enclosure);
        audit.record("CHANGE_ACTIVITY", "ENCLOSURE", id, active ? "Вольер включён" : "Вольер отключён");
        return saved;
    }

    public void delete(Long enclosureId) {
        enclosureRepo
                .findById(enclosureId)
                .orElseThrow(() -> new NotFoundException("Вольер для удаления не найден"));
        if (bookingRepo.existsByEnclosureId(enclosureId)) {
            throw new BusinessRuleException("Невозможно удалить вольер с существующими бронированиями");
        }
        enclosureRepo.deleteById(enclosureId);
    }

    public List<Enclosure> getAll() {
        return enclosureRepo.findAll();
    }

    public Enclosure getById(Long enclosureId) {
        return enclosureRepo.findById(enclosureId).orElseThrow(() -> new NotFoundException("Вольер с id " + enclosureId + " не найден"));
    }

}
