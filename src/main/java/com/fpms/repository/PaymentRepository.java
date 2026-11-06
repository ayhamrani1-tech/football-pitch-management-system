package com.fpms.repository;

import com.fpms.domain.Payment;
import com.fpms.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBookingId(Long bookingId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = com.fpms.domain.PaymentStatus.PAID")
    BigDecimal sumPaidRevenue();

    long countByStatus(PaymentStatus status);

    @Query("""
            select p from Payment p join fetch p.booking b join fetch b.pitch join fetch b.customer
            where (:status is null or p.status = :status)
            order by p.createdAt desc
            """)
    List<Payment> findAllWithBooking(@Param("status") PaymentStatus status);
}
