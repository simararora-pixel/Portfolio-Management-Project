package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "client_profiles")
public class ClientProfile {
    @Id
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "risk_profile", length = 20)
    private String riskProfile;

    @Column(name = "investment_objective", length = 200)
    private String investmentObjective;

    @Column(name = "investment_horizon_years")
    private Integer investmentHorizonYears;

    @Column(name = "constraints_note")
    private String constraintsNote;

    @Column(name = "manager_notes")
    private String managerNotes;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getRiskProfile() { return riskProfile; }
    public void setRiskProfile(String riskProfile) { this.riskProfile = riskProfile; }
    public String getInvestmentObjective() { return investmentObjective; }
    public void setInvestmentObjective(String investmentObjective) { this.investmentObjective = investmentObjective; }
    public Integer getInvestmentHorizonYears() { return investmentHorizonYears; }
    public void setInvestmentHorizonYears(Integer investmentHorizonYears) { this.investmentHorizonYears = investmentHorizonYears; }
    public String getConstraintsNote() { return constraintsNote; }
    public void setConstraintsNote(String constraintsNote) { this.constraintsNote = constraintsNote; }
    public String getManagerNotes() { return managerNotes; }
    public void setManagerNotes(String managerNotes) { this.managerNotes = managerNotes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
