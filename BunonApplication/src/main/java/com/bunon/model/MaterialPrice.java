package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** F13 - one price of a material seen on a given day (price per unit, in Taka). */
@Entity
public class MaterialPrice {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Material material;

    private double pricePerUnit;
    private String supplier;
    private LocalDate recordedOn;

    @ManyToOne
    private Weaver recordedBy;

    public MaterialPrice() { }

    public MaterialPrice(Material material, double pricePerUnit, String supplier, LocalDate recordedOn, Weaver recordedBy) {
        this.material = material; this.pricePerUnit = pricePerUnit; this.supplier = supplier;
        this.recordedOn = recordedOn; this.recordedBy = recordedBy;
    }

    public String getPriceText() { return Fmt.taka(pricePerUnit); }
    public String getLabel() { return Fmt.taka(pricePerUnit) + " / " + material.getUnit(); }

    public Long getId() { return id; }
    public Material getMaterial() { return material; }
    public double getPricePerUnit() { return pricePerUnit; }
    public String getSupplier() { return supplier; }
    public LocalDate getRecordedOn() { return recordedOn; }
    public Weaver getRecordedBy() { return recordedBy; }
}
