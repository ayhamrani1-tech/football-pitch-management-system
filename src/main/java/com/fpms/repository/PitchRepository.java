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
     * Row-level write lock on the pitch. Every booking write for a pitch takes this
     * lock first, so concurrent requests for the same pitch are serialised and the
     * overlap check that follows cannot race.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pitch p where p.id = :id")
    Optional<Pitch> findByIdForUpdate(@Param("id") Long id);
}
