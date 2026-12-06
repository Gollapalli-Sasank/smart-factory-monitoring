package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "spare_parts")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SparePart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String partCode;

    private String name;
    private String supplier;
    private int availableQuantity;
    private int minimumStock;
    private double unitPrice;
}
