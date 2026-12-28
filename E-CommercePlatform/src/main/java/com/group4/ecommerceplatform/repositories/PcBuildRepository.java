package com.group4.ecommerceplatform.repositories;

import com.group4.ecommerceplatform.entities.PcBuild;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PcBuildRepository extends JpaRepository<PcBuild, Integer> {
    List<PcBuild> findByUserIdOrderByUpdatedAtDesc(Integer userId);
    Optional<PcBuild> findByIdAndUserId(Integer id, Integer userId);
}
