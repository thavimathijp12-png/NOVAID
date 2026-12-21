package com.novaid.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "digital_items",
        indexes = {
                @Index(name = "idx_items_unique_code", columnList = "unique_item_code", unique = true),
                @Index(name = "idx_items_public_token", columnList = "public_token", unique = true),
                @Index(name = "idx_items_owner_id", columnList = "owner_id"),
                @Index(name = "idx_items_owner_status", columnList = "owner_id, status"),
                @Index(name = "idx_items_owner_category", columnList = "owner_id, category")
        }
)
public class DigitalItem extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "owner_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_digital_items_owner")
    )
    private User owner;

    @Column(name = "unique_item_code", nullable = false, unique = true, length = 32)
    private String uniqueItemCode;

    @Column(name = "public_token", nullable = false, unique = true, length = 64)
    private String publicToken;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private ItemCategory category;

    @Column(name = "brand", nullable = false, length = 80)
    private String brand;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Lob
    @Column(name = "image_url", length = 16777215)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Column(name = "lost_mode_active", nullable = false)
    private boolean lostModeActive = false;

    @Column(name = "lost_at")
    private java.time.Instant lostAt;

    @Column(name = "lost_message", length = 500)
    private String lostMessage;

    @Column(name = "show_public_description", nullable = false)
    private boolean showPublicDescription = true;

    public Long getId() {
        return id;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public String getUniqueItemCode() {
        return uniqueItemCode;
    }

    public void setUniqueItemCode(String uniqueItemCode) {
        this.uniqueItemCode = uniqueItemCode;
    }

    public String getPublicToken() {
        return publicToken;
    }

    public void setPublicToken(String publicToken) {
        this.publicToken = publicToken;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ItemCategory getCategory() {
        return category;
    }

    public void setCategory(ItemCategory category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }

    public boolean isLostModeActive() {
        return lostModeActive;
    }

    public void setLostModeActive(boolean lostModeActive) {
        this.lostModeActive = lostModeActive;
    }

    public java.time.Instant getLostAt() {
        return lostAt;
    }

    public void setLostAt(java.time.Instant lostAt) {
        this.lostAt = lostAt;
    }

    public String getLostMessage() {
        return lostMessage;
    }

    public void setLostMessage(String lostMessage) {
        this.lostMessage = lostMessage;
    }

    public boolean isShowPublicDescription() {
        return showPublicDescription;
    }

    public void setShowPublicDescription(boolean showPublicDescription) {
        this.showPublicDescription = showPublicDescription;
    }
}
