package com.fpms.repository;

import com.fpms.domain.Pitch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PitchRepository extends JpaRepository<Pitch, Long> {

    List<Pitch> findByActiveTrueOrderByNameAsc();

    List<Pitch> findAllByOrderByNameAsc();

    long countByActiveTrue();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /**
     * Serialises booking creation, rescheduling and pitch-specific blocks before checking conflicts.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pitch p where p.id = :id")
    Optional<Pitch> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pitch p order by p.id")
    List<Pitch> lockAllInIdOrder();
}
