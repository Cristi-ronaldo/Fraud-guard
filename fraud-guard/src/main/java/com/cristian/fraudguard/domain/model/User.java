package com.cristian.fraudguard.domain.model;

import java.util.Set;

/**
 * Modelo de dominio del usuario evaluado.
 */
public class User {

    private final String id;
    private final String email;
    private final boolean blacklisted;
    private final Set<String> usualCountries;
    private final int riskScore;

    public User(String id, String email, boolean blacklisted, Set<String> usualCountries, int riskScore) {
        this.id = id;
        this.email = email;
        this.blacklisted = blacklisted;
        this.usualCountries = usualCountries == null ? Set.of() : Set.copyOf(usualCountries);
        this.riskScore = riskScore;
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

    public Set<String> getUsualCountries() {
        return usualCountries;
    }

    public int getRiskScore() {
        return riskScore;
    }
}
