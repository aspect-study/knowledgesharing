package com.aspect.knowledgesharing.repository;

import com.aspect.knowledgesharing.config.database.logger.DatabaseInfoLogger;
import com.aspect.knowledgesharing.model.CarWash;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CarWashRepository extends
        JpaRepository<CarWash, Long> {
}
