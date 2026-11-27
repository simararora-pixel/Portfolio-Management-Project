package com.finvest.backend.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "asset_categories")
public class AssetCategory {
    @Id
    @Column(name = "category_name", length = 50)
    private String name;

    @Column(name = "description", length = 200)
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return Boolean.TRUE.equals(active); }
    public void setActive(boolean active) { this.active = active; }
}
