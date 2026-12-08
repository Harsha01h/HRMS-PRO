package com.hrmspro.modules.settings.repository;

import com.hrmspro.modules.settings.domain.Holiday;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayRepository extends JpaRepository<Holiday, UUID> {

    List<Holiday> findAllByOrderByHolidayDateAsc();

    boolean existsByHolidayDateAndNameIgnoreCase(LocalDate holidayDate, String name);

    boolean existsByHolidayDateAndNameIgnoreCaseAndIdNot(LocalDate holidayDate, String name, UUID id);

    Optional<Holiday> findFirstByHolidayDateAndArchivedFalseAndActiveTrue(LocalDate holidayDate);

    List<Holiday> findByHolidayDateBetweenAndArchivedFalseAndActiveTrueOrderByHolidayDateAsc(
        LocalDate startDate,
        LocalDate endDate
    );
}
