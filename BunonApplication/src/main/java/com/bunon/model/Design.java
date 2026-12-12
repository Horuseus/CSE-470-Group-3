package com.bunon.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Design {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String motifImage;

    @Column(length = 300)
    private String fingerprint;

    @Column(columnDefinition = "MEDIUMTEXT")
    private String embedding;

    private String embeddingModel;

    private LocalDateTime registeredOn;

    @ManyToOne
    private Weaver weaver;

    public Design() { }

    public Design(String title, String motifImage, String fingerprint, LocalDateTime registeredOn, Weaver weaver) {
        this.title = title; this.motifImage = motifImage; this.fingerprint = fingerprint;
        this.registeredOn = registeredOn; this.weaver = weaver;
    }

    public Design(String title, String motifImage, String fingerprint, String embedding, String embeddingModel,
                  LocalDateTime registeredOn, Weaver weaver) {
        this(title, motifImage, fingerprint, registeredOn, weaver);
        this.embedding = embedding; this.embeddingModel = embeddingModel;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getMotifImage() { return motifImage; }
    public String getFingerprint() { return fingerprint; }
    public String getEmbedding() { return embedding; }
    public String getEmbeddingModel() { return embeddingModel; }
    public LocalDateTime getRegisteredOn() { return registeredOn; }
    public Weaver getWeaver() { return weaver; }

    public void setFingerprint(String fingerprint) { this.fingerprint = fingerprint; }
    public void setEmbedding(String embedding) { this.embedding = embedding; }
    public void setEmbeddingModel(String embeddingModel) { this.embeddingModel = embeddingModel; }
}
