package com.fpms.repository;

import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    @Query("""
            select b from Booking b
            where b.pitch.id = :pitchId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            order by b.startTime
            """)
    List<Booking> findOverlapping(@Param("pitchId") Long pitchId,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end,
                                  @Param("statuses") Collection<BookingStatus> statuses);

    @Query("""
            select b from Booking b join fetch b.pitch join fetch b.customer
            where b.startTime >= :from and b.startTime < :to
            order by b.startTime
            """)
    List<Booking> findStartingBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select b from Booking b join fetch b.pitch
            where b.customer.id = :customerId
            order by b.startTime desc
            """)
    List<Booking> findByCustomerId(@Param("customerId") Long customerId);

    Optional<Booking> findByReference(String reference);

    boolean existsByReference(String reference);

    long countByStartTimeGreaterThanEqualAndStartTimeLessThan(LocalDateTime from, LocalDateTime to);

    long countByStatus(BookingStatus status);

    long countByStatusInAndStartTimeAfter(Collection<BookingStatus> statuses, LocalDateTime after);

    boolean existsByPitchIdAndStatusInAndEndTimeAfter(Long pitchId, Collection<BookingStatus> statuses, LocalDateTime after);

    boolean existsByPitchId(Long pitchId);
}
