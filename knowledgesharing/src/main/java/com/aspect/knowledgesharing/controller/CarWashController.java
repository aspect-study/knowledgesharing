package com.aspect.knowledgesharing.controller;

import com.aspect.knowledgesharing.model.CarWash;
import com.aspect.knowledgesharing.service.CarWashService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/carwashes")
@RequiredArgsConstructor
public class CarWashController {

    private final CarWashService service;

    @PostMapping
    public ResponseEntity<CarWash>
    createAppointment(
    @Valid @RequestBody CarWash carWash
    ) {
        CarWash created = service.createAppointment(carWash);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }
}
