package lk.nexora.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    public String id;

    @Column(nullable = false)
    public String name;

    public String description;
    public String category;
    public String skillLevel;
    public String instructorName;
    public Integer moduleCount = 0;

    @Column(nullable = false)
    public Boolean isFree = true;

    @Column(nullable = false)
    public Boolean featuredOnHome = true;

    @Column(precision = 2, scale = 1, nullable = false)
    public BigDecimal averageRating = BigDecimal.ZERO;

    @Column(nullable = false)
    public Integer reviewCount = 0;

    @Column(nullable = false)
    public LocalDateTime createdAt = LocalDateTime.now();

    protected Course() {}

    public Course(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
