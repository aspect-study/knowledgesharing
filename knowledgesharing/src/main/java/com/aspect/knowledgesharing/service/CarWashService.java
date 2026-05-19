package com.aspect.knowledgesharing.service;

import com.aspect.knowledgesharing.model.CarWash;
import com.aspect.knowledgesharing.repository.CarWashRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CarWashService {

    private final CarWashRepository repository;

    public CarWash createAppointment(CarWash carWash) {
        repository.save(carWash);
        return carWash;
    }
}
