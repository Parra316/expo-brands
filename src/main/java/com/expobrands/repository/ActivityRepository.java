package com.expobrands.repository;

import com.expobrands.domain.entity.Activity;
import com.expobrands.domain.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findByBrandAndActiveTrue(Brand brand);
    List<Activity> findByBrand(Brand brand);
}
