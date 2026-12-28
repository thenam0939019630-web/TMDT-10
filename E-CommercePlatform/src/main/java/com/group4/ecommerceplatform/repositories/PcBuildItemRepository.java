package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.PcBuildItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PcBuildItemRepository extends JpaRepository<PcBuildItem, Integer> {
    List<PcBuildItem> findByPcBuildId(Integer buildId);
    void deleteByPcBuildId(Integer buildId);
}
