package com.bunon.model;

import jakarta.persistence.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** F11 + F13 - a raw material (yarn, dye...) that members buy together and whose price is tracked. */
@Entity
public class Material {

    public static final Map<String, String> CATEGORY_LABELS = new LinkedHashMap<>();
    static {
        CATEGORY_LABELS.put("YARN", "Yarn");
        CATEGORY_LABELS.put("DYE", "Dye");
        CATEGORY_LABELS.put("OTHER", "Other");
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String name;

    private String category;
    private String unit;           // kg, litre, ...

    public Material() { }

    public Material(String name, String category, String unit) {
        this.name = name; this.category = category; this.unit = unit;
    }

    public String getCategoryLabel() { return CATEGORY_LABELS.getOrDefault(category, category); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
}
