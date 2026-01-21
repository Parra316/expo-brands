package com.expobrands.repository;

import com.expobrands.domain.entity.Activity;
import com.expobrands.domain.entity.UserScore;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserScoreRepository extends JpaRepository<UserScore, Long> {

    @Query("SELECT us FROM UserScore us " +
           "JOIN us.activity a " +
           "WHERE a.brand.id = :brandId " +
           "ORDER BY us.score DESC")
    List<UserScore> findTopScoresByBrand(@Param("brandId") Long brandId, Pageable pageable);

    int countByActivityAndScoreGreaterThan(Activity activity, Integer score);

    List<UserScore> findByVisitorIdOrderByCompletedAtDesc(String visitorId);
}
