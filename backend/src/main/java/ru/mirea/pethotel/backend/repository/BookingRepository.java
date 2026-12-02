package ru.mirea.pethotel.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.pethotel.backend.domain.entity.Booking;
import ru.mirea.pethotel.backend.domain.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    List<Booking> findByPetOwnerId(Long ownerId);

    Optional<Booking> findByCode(String code);

    @Query("""
            select count(b) > 0
            from Booking b
            where b.enclosure.id = :enclosureId
              and b.status in :statuses
              and b.endDate >= :start
              and b.startDate <= :end
              and (:excludeId is null or b.id <> :excludeId)
            """)
    boolean hasOverlappingBookings(
            @Param("enclosureId") Long enclosureId,
            @Param("statuses") List<BookingStatus> statuses,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            @Param("excludeId") UUID excludeId);


    @Query("""
            select b
            from Booking b
            where b.endDate >= :from
            and b.startDate <= :to
            """)
    List<Booking> findByDateRange(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    Page<Booking> findByArchived(boolean archived, Pageable pageable);

    List<Booking> findByStatus(BookingStatus status);

    boolean existsByEnclosureId(Long enclosureId);

    boolean existsByPetId(Long petId);

    @Query("""
            select b from Booking b
            where b.archived = :archived
              and (:status is null or b.status = :status)
              and (:enclosureId is null or b.enclosure.id = :enclosureId)
              and (:specialCare is null or b.specialCare = :specialCare)
            
              and (
                  cast(:search as String) is null
                  or lower(b.code) like lower(concat('%', cast(:search as String), '%'))
                  or lower(b.comment) like lower(concat('%', cast(:search as String), '%'))
                  or lower(b.pet.name) like lower(concat('%', cast(:search as String), '%'))
              )
            
              and (:tag is null or :tag member of b.tags)
            
              and (
                  :priceComparison is null
                  or (:priceComparison = 'EQ' and b.totalPrice = :price)
                  or (:priceComparison = 'GT' and b.totalPrice > :price)
                  or (:priceComparison = 'GTE' and b.totalPrice >= :price)
                  or (:priceComparison = 'LT' and b.totalPrice < :price)
                  or (:priceComparison = 'LTE' and b.totalPrice <= :price)
              )
            
              and (
                  :stage is null
                  or (
                      :stage = 'NOT_APPLICABLE'
                      and b.status in (
                          ru.mirea.pethotel.backend.domain.enums.BookingStatus.PENDING,
                          ru.mirea.pethotel.backend.domain.enums.BookingStatus.DENIED,
                          ru.mirea.pethotel.backend.domain.enums.BookingStatus.CANCELLED
                      )
                  )
                  or (
                      :stage = 'UPCOMING'
                      and b.status = ru.mirea.pethotel.backend.domain.enums.BookingStatus.ACCEPTED
                      and b.startDate > :today
                  )
                  or (
                      :stage = 'IN_HOTEL'
                      and b.status = ru.mirea.pethotel.backend.domain.enums.BookingStatus.ACCEPTED
                      and b.startDate <= :today
                      and b.endDate >= :today
                  )
                  or (
                      :stage = 'FINISHED'
                      and (
                          b.status = ru.mirea.pethotel.backend.domain.enums.BookingStatus.COMPLETED
                          or (
                              b.status = ru.mirea.pethotel.backend.domain.enums.BookingStatus.ACCEPTED
                              and b.endDate < :today
                          )
                      )
                  )
              )
            """)
    Page<Booking> findFiltered(
            @Param("archived") Boolean archived,
            @Param("status") BookingStatus status,
            @Param("enclosureId") Long enclosureId,
            @Param("specialCare") Boolean specialCare,
            @Param("search") String search,
            @Param("tag") String tag,
            @Param("priceComparison") String priceComparison,
            @Param("price") BigDecimal price,
            @Param("stage") String stage,
            @Param("today") LocalDate today,
            Pageable pageable
    );


}
