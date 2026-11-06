package com.fpms.repository;

import com.fpms.domain.PricingRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PricingRuleRepository extends JpaRepository<PricingRule, Long> {

    @Query("select r from PricingRule r left join fetch r.pitch where r.active = true")
    List<PricingRule> findActiveRules();

    @Query("select r from PricingRule r left join fetch r.pitch order by r.id")
    List<PricingRule> findAllWithPitch();
}
