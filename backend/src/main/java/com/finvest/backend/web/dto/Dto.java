package com.finvest.backend.web.dto;

import com.finvest.backend.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * All request and response bodies of the REST API, grouped in one place.
 * Requests carry validation annotations; responses are plain read-only records.
 */
public final class Dto {
    private Dto() {
    }

    // ---------------------------------------------------------------- auth & users
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record LoginResponse(String token, LocalDateTime expiresAt, UserView user) {}

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 8, max = 72, message = "must be 8-72 characters") String newPassword) {}

    public record UpdateMeRequest(@NotBlank @Size(max = 100) String name, @Size(max = 20) String phone) {}

    public record UserView(Integer id, String name, String email, Role role, String roleLabel, boolean active,
                           String phone, LocalDateTime createdAt, LocalDateTime lastLoginAt,
                           Integer managerId, String managerName, boolean passwordSet) {}

    public record CreateUserRequest(@NotBlank @Size(max = 100) String name,
                                    @NotBlank @Email @Size(max = 150) String email,
                                    @NotNull Role role,
                                    @NotBlank @Size(min = 8, max = 72, message = "must be 8-72 characters") String password,
                                    @Size(max = 20) String phone,
                                    Integer managerId) {}

    public record UpdateUserRequest(@NotBlank @Size(max = 100) String name,
                                    @NotBlank @Email @Size(max = 150) String email,
                                    @NotNull Role role,
                                    @Size(max = 20) String phone) {}

    public record ResetPasswordRequest(@NotBlank @Size(min = 8, max = 72, message = "must be 8-72 characters") String newPassword) {}

    public record AssignManagerRequest(@NotNull Integer managerId) {}

    public record ClientSummary(Integer id, String name, String email, String phone, boolean active,
                                Integer managerId, String managerName, String riskProfile,
                                int portfolioCount, BigDecimal totalValue, long openAlerts, long pendingRequests) {}

    public record ClientProfileView(Integer userId, String riskProfile, String investmentObjective,
                                    Integer investmentHorizonYears, String constraintsNote, String managerNotes,
                                    LocalDateTime updatedAt) {}

    public record ClientProfileRequest(@Pattern(regexp = "Conservative|Moderate|Aggressive") String riskProfile,
                                       @Size(max = 200) String investmentObjective,
                                       @Min(0) @Max(60) Integer investmentHorizonYears,
                                       @Size(max = 2000) String constraintsNote,
                                       @Size(max = 2000) String managerNotes) {}

    // ---------------------------------------------------------------- portfolios
    public record PortfolioSummary(Integer id, String name, Integer ownerId, String ownerName,
                                   Integer managerId, String managerName,
                                   BigDecimal holdingsValue, BigDecimal cash, BigDecimal totalValue,
                                   BigDecimal costBasis, BigDecimal unrealizedPnl, BigDecimal unrealizedPnlPct,
                                   int holdingsCount, BigDecimal storedTotalValue, boolean storedValueMismatch,
                                   LocalDateTime createdAt, long openAlerts) {}

    public record HoldingView(Integer holdingId, Integer assetId, String ticker, String assetName, String assetType,
                              int quantity, BigDecimal averagePrice, BigDecimal currentPrice, BigDecimal marketValue,
                              BigDecimal costBasis, BigDecimal unrealizedPnl, BigDecimal returnPct,
                              BigDecimal weightPct) {}

    public record AllocationSlice(String label, BigDecimal value, BigDecimal weightPct) {}

    public record PortfolioDetail(PortfolioSummary summary, List<HoldingView> holdings,
                                  List<AllocationSlice> allocationByAsset, List<AllocationSlice> allocationByType,
                                  BigDecimal realizedPnl, BigDecimal netContributions, List<String> dataNotes) {}

    public record CreatePortfolioRequest(@NotNull Integer clientId, @NotBlank @Size(max = 100) String name,
                                         @PositiveOrZero BigDecimal initialCash) {}

    public record UpdatePortfolioRequest(@NotBlank @Size(max = 100) String name, Integer ownerId) {}

    public record TradeRequest(@NotBlank @Pattern(regexp = "BUY|SELL") String type,
                               @NotNull Integer assetId,
                               @NotNull @Positive @Max(10_000_000) Integer quantity,
                               @Size(max = 255) String note) {}

    public record CashRequest(@NotBlank @Pattern(regexp = "DEPOSIT|WITHDRAW") String type,
                              @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount,
                              @Size(max = 255) String note) {}

    public record TradeView(Integer id, Integer portfolioId, String portfolioName, String type, Integer assetId,
                            String ticker, String assetName, int quantity, BigDecimal price, BigDecimal amount,
                            BigDecimal realizedPnl, LocalDateTime date, String executedBy, String note) {}

    public record CashMovementView(Integer id, String type, BigDecimal amount, String note, LocalDateTime createdAt) {}

    public record PerformancePoint(LocalDate date, BigDecimal value) {}

    // ---------------------------------------------------------------- assets & market data
    public record AssetView(Integer id, String name, String ticker, String assetType, BigDecimal currentPrice,
                            long priceHistoryPoints) {}

    public record AssetRequest(@NotBlank @Size(max = 150) String name,
                               @NotBlank @Size(max = 30) @Pattern(regexp = "[A-Za-z0-9&._-]+") String ticker,
                               @NotBlank @Size(max = 50) String assetType,
                               @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal currentPrice) {}

    public record PriceUpdateRequest(@NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal price) {}

    public record PricePoint(LocalDate date, BigDecimal close) {}

    public record ImportResult(int rowsRead, int rowsImported, int rowsSkipped, List<String> errors) {}

    public record BenchmarkView(Integer id, String name, String ticker, long pricePoints) {}

    // ---------------------------------------------------------------- requests
    public record CreateInvestmentRequest(@NotNull Integer portfolioId,
                                          @NotBlank @Pattern(regexp = "BUY|SELL|DEPOSIT|WITHDRAW") String type,
                                          Integer assetId,
                                          @Positive @Max(10_000_000) Integer quantity,
                                          @Positive @Digits(integer = 13, fraction = 2) BigDecimal amount,
                                          @Size(max = 1000) String note) {}

    public record DecisionRequest(@Size(max = 1000) String reason) {}

    public record RequestView(Integer id, Integer portfolioId, String portfolioName, Integer clientId,
                              String clientName, String type, Integer assetId, String ticker, String assetName,
                              Integer quantity, BigDecimal amount, BigDecimal estimatedValue, String note,
                              String status, String decidedBy, String decisionReason, Integer transactionId,
                              LocalDateTime createdAt, LocalDateTime decidedAt) {}

    // ---------------------------------------------------------------- notifications, audit, settings
    public record NotificationView(Integer id, String message, boolean read, LocalDateTime createdAt,
                                   String category, String link) {}

    public record AuditView(Long id, Integer actorId, String actorName, String action, String entityType,
                            String entityId, String details, LocalDateTime createdAt) {}

    public record SettingView(String key, String value, String description, LocalDateTime updatedAt) {}

    public record SettingUpdate(@Size(max = 200) String value) {}

    public record CategoryView(String name, String description, boolean active) {}

    public record CategoryRequest(@NotBlank @Size(max = 50) String name, @Size(max = 200) String description,
                                  Boolean active) {}

    // ---------------------------------------------------------------- risk
    public record LimitView(Integer id, Integer portfolioId, String metric, String metricLabel, BigDecimal threshold,
                            String severity, boolean active, String scope) {}

    public record LimitRequest(Integer portfolioId,
                               @NotBlank String metric,
                               @NotNull @DecimalMin("0") BigDecimal threshold,
                               @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH") String severity,
                               Boolean active) {}

    public record MetricCheck(String metric, String label, Double value, BigDecimal threshold, String severity,
                              String status, String explanation, String recommendation) {}

    public record RiskEvaluation(Integer portfolioId, String portfolioName, List<MetricCheck> checks,
                                 Integer riskScore, String riskLevel, List<String> scoreNotes,
                                 LocalDateTime evaluatedAt) {}

    public record AlertView(Integer id, Integer portfolioId, String portfolioName, String metric, String metricLabel,
                            BigDecimal observedValue, BigDecimal threshold, String severity, String message,
                            String status, LocalDateTime createdAt, LocalDateTime lastCheckedAt,
                            LocalDateTime resolvedAt) {}

    public record AssessmentView(Integer id, Integer riskScore, String riskLevel, LocalDate assessmentDate) {}

    // ---------------------------------------------------------------- rebalancing
    public record TargetItem(@NotNull Integer assetId,
                             @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal targetWeightPct) {}

    public record TargetsRequest(@NotNull @Valid List<TargetItem> targets) {}

    public record TargetView(Integer assetId, String ticker, String assetName, BigDecimal targetWeightPct,
                             BigDecimal currentWeightPct, BigDecimal driftPct) {}

    public record ProposedTrade(String type, Integer assetId, String ticker, int quantity, BigDecimal estimatedPrice,
                                BigDecimal estimatedAmount) {}

    public record ProposalView(Integer id, Integer portfolioId, String status, List<ProposedTrade> trades,
                               String beforeAllocation, String afterAllocation, LocalDateTime createdAt,
                               LocalDateTime executedAt) {}

    // ---------------------------------------------------------------- analytics
    public record SeriesStats(LocalDate from, LocalDate to, int observations, int returnsCount, String frequency,
                              Double periodsPerYear, Double periodReturnPct, Double annualizedVolatilityPct,
                              Double periodVolatilityPct, Double maxDrawdownPct, Double varPct, BigDecimal varAmount,
                              Double varConfidence, Integer varHorizonPeriods, Double sharpeRatio,
                              Double riskFreeRatePct, Double beta, Double benchmarkReturnPct, Double excessReturnPct,
                              String benchmarkName, boolean cashFlowAdjusted, List<String> notes) {}

    public record ContributionRow(Integer assetId, String ticker, String assetName, String assetType,
                                  Double returnPct, BigDecimal pnl, Double contributionPctPoints,
                                  Double shareOfTotalPnlPct, Double weightPct) {}

    public record PortfolioAnalytics(Integer portfolioId, String portfolioName, LocalDateTime asOf,
                                     PortfolioSummary summary, List<AllocationSlice> allocationByAsset,
                                     List<AllocationSlice> allocationByType, Double hhi, Double effectiveHoldings,
                                     Double largestPositionPct, SeriesStats series, List<PerformancePoint> values,
                                     List<ContributionRow> sincePurchase, String periodContributionBasis,
                                     List<ContributionRow> periodContribution, ContributionRow bestByReturn,
                                     ContributionRow worstByReturn, ContributionRow topContributor,
                                     ContributionRow topDetractor, List<String> notes) {}

    public record AssetPerformanceRow(Integer assetId, String ticker, String assetName, String assetType,
                                      BigDecimal currentPrice, LocalDate from, LocalDate to, BigDecimal startPrice,
                                      BigDecimal endPrice, Double returnPct, Double annualizedVolatilityPct,
                                      Double maxDrawdownPct, int observations, BigDecimal exposureValue,
                                      Double exposureWeightPct, String status) {}

    public record AssetAnalytics(LocalDate from, LocalDate to, List<AssetPerformanceRow> rows,
                                 AssetPerformanceRow bestByReturn, AssetPerformanceRow worstByReturn,
                                 AssetPerformanceRow highestVolatility, AssetPerformanceRow largestExposure,
                                 List<String> notes) {}

    public record PortfolioRank(Integer portfolioId, String portfolioName, String ownerName,
                                BigDecimal totalValue, BigDecimal unrealizedPnl, BigDecimal unrealizedPnlPct,
                                Double periodReturnPct, Double annualizedVolatilityPct, Double sharpeRatio,
                                Double returnPerVolatility, Double maxDrawdownPct, Double hhi, long openAlerts,
                                int observations) {}

    public record Rankings(LocalDate from, LocalDate to, List<PortfolioRank> rows, PortfolioRank bestByReturn,
                           PortfolioRank worstByReturn, PortfolioRank bestRiskAdjusted, String riskAdjustedMetric,
                           PortfolioRank mostConcentrated, List<AlertView> breaches, List<String> notes) {}

    // ---------------------------------------------------------------- dashboards
    public record AdminDashboard(long totalUsers, long admins, long managers, long clients, long activeUsers,
                                 long portfolios, long assets, BigDecimal aum, long pendingRequests, long openAlerts,
                                 List<TradeView> recentTrades, List<AuditView> recentActivity,
                                 List<AlertView> alerts, List<PortfolioSummary> portfoliosNeedingReview,
                                 List<String> dataQuality) {}

    public record ManagerDashboard(long clients, long portfolios, BigDecimal aum, BigDecimal unrealizedPnl,
                                   long pendingRequests, long openAlerts, List<PortfolioRank> topPortfolios,
                                   List<RequestView> pending, List<AlertView> alerts, List<TradeView> recentTrades,
                                   List<AllocationSlice> allocationByType) {}

    public record ClientDashboard(List<PortfolioSummary> portfolios, BigDecimal totalValue, BigDecimal cash,
                                  BigDecimal costBasis, BigDecimal unrealizedPnl, BigDecimal unrealizedPnlPct,
                                  List<AllocationSlice> allocationByType, List<HoldingView> holdings,
                                  List<TradeView> recentTrades, List<RequestView> requests, List<AlertView> alerts,
                                  String managerName) {}

    public record StatementData(PortfolioDetail portfolio, PortfolioAnalytics analytics, List<TradeView> trades,
                                List<CashMovementView> cashMovements, LocalDateTime generatedAt,
                                String generatedFor) {}
}
