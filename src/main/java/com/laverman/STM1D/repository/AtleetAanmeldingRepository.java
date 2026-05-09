package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.AtleetAanmelding;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AtleetAanmeldingRepository extends JpaRepository<AtleetAanmelding, Long> {
    List<AtleetAanmelding> findAllByOrderByAangemeldOpDesc();
    List<AtleetAanmelding> findByGoedgekeurd(boolean goedgekeurd);
}