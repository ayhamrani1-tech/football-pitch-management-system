package com.fpms.repository;

import com.fpms.domain.BlockedTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BlockedTimeRepository extends JpaRepository<BlockedTime, Long> {

    /** Blocks on the given pitch or facility-wide blocks (pitch is null) overlapping the range. */
    @Query("""
            select b from BlockedTime b left join fetch b.pitch
            where (b.pitch is null or b.pitch.id = :pitchId)
              and b.startTime < :end
              and b.endTime > :start
            order by b.startTime
            """)
    List<BlockedTime> findOverlapping(@Param("pitchId") Long pitchId,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    @Query("""
            select b from BlockedTime b left join fetch b.pitch
            where b.startTime < :to and b.endTime > :from
            order by b.startTime
            """)
    List<BlockedTime> findInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
