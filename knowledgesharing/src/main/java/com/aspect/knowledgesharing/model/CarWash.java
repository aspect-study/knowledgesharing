package com.aspect.knowledgesharing.model;

import java.time.LocalDateTime;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "car_wash",
		indexes = { // Define indexes here
				@Index(name = "idx_license_plate", columnList = "license_plate", unique = true), // Unique index on license_plate
				@Index(name = "idx_owner_car_model", columnList = "owner_name, car_model"), // Composite index
				@Index(name = "idx_appointment_date", columnList = "appointment_date") // Index on appointment date
		}
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CarWash {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "Car owner's name is mandatory")
	private String ownerName;

	@NotBlank(message = "Car model is mandatory")
	private String carModel;

	@NotBlank(message = "License plate is mandatory")
	private String licensePlate;

	@NotNull(message = "Wash package is mandatory")
	private WashPackage washPackage;

	private LocalDateTime appointmentDate;

//	// A field for when the record was created, set by the DB
//	@Column(name = "created_at")
//	@Column(name = "created_at", insertable = false, updatable = false,
//			columnDefinition = "DATETIME DEFAULT CURRENT_TIMESTAMP")
//	private LocalDateTime createdAt;
//
//	// A field for the last update time, updated by the DB
// 	@Column(name = "updated_at")
//	@Column(name = "updated_at", insertable = false, updatable = false,
//			columnDefinition = "DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
//	private LocalDateTime updatedAt;
	
	public enum WashPackage {
		BASIC, 
		PREMIUM, 
		DELUXE
	}

	
}
