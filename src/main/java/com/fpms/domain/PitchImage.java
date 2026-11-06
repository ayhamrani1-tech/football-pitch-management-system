package com.fpms.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "pitch_images")
@Getter
@Setter
@NoArgsConstructor
public class PitchImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitch_id")
    private Pitch pitch;

    @Column(nullable = false, length = 300)
    private String url;

    @Column(length = 150)
    private String caption;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public PitchImage(Pitch pitch, String url, String caption, int sortOrder, LocalDateTime now) {
        this.pitch = pitch;
        this.url = url;
        this.caption = caption;
        this.sortOrder = sortOrder;
        this.createdAt = now;
    }
}
