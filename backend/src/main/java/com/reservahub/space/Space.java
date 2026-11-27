package com.reservahub.space;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "spaces")
public class Space {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SpaceType type;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "hourly_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyPrice;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Space() {}

    public Space(String name, String description, SpaceType type, int capacity, BigDecimal hourlyPrice) {
        update(name, description, type, capacity, hourlyPrice);
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public void update(String name, String description, SpaceType type, int capacity, BigDecimal hourlyPrice) {
        this.name = name;
        this.description = description;
        this.type = type;
        this.capacity = capacity;
        this.hourlyPrice = hourlyPrice;
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public SpaceType getType() { return type; }
    public int getCapacity() { return capacity; }
    public BigDecimal getHourlyPrice() { return hourlyPrice; }
    public boolean isActive() { return active; }
}
