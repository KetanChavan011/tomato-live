package com.tomato.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "riders")
public class Rider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private Double latitude;

    private Double longitude;

    private LocalDateTime lastLocationUpdate;

    private boolean available = true;

    private Integer capacity = 2;

    private Integer activeOrders = 0;
}
