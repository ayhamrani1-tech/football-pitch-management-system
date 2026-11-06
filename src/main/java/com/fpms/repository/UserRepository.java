package com.fpms.repository;

import com.fpms.domain.Role;
import com.fpms.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    long countByRoleAndCreatedAtBetween(Role role, LocalDateTime from, LocalDateTime to);

    List<User> findByRoleAndEnabledTrue(Role role);

    List<User> findByRoleInOrderByFullNameAsc(Collection<Role> roles);

    @Query("""
            select u from User u
            where u.role = :role
              and (:q = '' or lower(u.fullName) like concat('%', :q, '%')
                   or lower(u.email) like concat('%', :q, '%')
                   or u.phone like concat('%', :q, '%'))
            order by u.fullName asc
            """)
    List<User> search(@Param("role") Role role, @Param("q") String q);
}
