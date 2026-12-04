package com.cristian.fraudguard.persistence.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(nullable = false, length = 120)
    private String email;

    @Column(nullable = false)
    private boolean blacklisted;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_usual_countries", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "country", length = 2)
    private Set<String> usualCountries = new HashSet<>();

    protected UserEntity() {
    }

    public UserEntity(String id, String email, boolean blacklisted, int riskScore, Set<String> usualCountries) {
        this.id = id;
        this.email = email;
        this.blacklisted = blacklisted;
        this.riskScore = riskScore;
        this.usualCountries = usualCountries == null ? new HashSet<>() : new HashSet<>(usualCountries);
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public boolean isBlacklisted() {
        return blacklisted;
    }

    public void setBlacklisted(boolean blacklisted) {
        this.blacklisted = blacklisted;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public Set<String> getUsualCountries() {
        return usualCountries;
    }
}
