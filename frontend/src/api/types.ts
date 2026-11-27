// Mirrors backend/src/main/java/com/finvest/backend/web/dto/Dto.java
// Money values arrive as JSON numbers; dates as ISO strings.

export type Role = 'ADMIN' | 'MANAGER' | 'CLIENT'

export interface UserView {
  id: number
  name: string
  email: string
  role: Role
  roleLabel: string
  active: boolean
  phone: string | null
  createdAt: string | null
  lastLoginAt: string | null
  managerId: number | null
  managerName: string | null
  passwordSet: boolean
}

export interface LoginResponse {
  token: string
  expiresAt: string
  user: UserView
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export interface ApiError {
  status: number
  error: string
  message: string
  fieldErrors: Record<string, string> | null
}

export interface ClientSummary {
  id: number
  name: string
  email: string
  phone: string | null
  active: boolean
  managerId: number | null
  managerName: string | null
  riskProfile: string | null
  portfolioCount: number
  totalValue: number
  openAlerts: number
  pendingRequests: number
}

export interface ClientProfile {
  userId: number
  riskProfile: string | null
  investmentObjective: string | null
  investmentHorizonYears: number | null
  constraintsNote: string | null
  managerNotes: string | null
  updatedAt: string | null
}

export interface PortfolioSummary {
  id: number
  name: string
  ownerId: number | null
  ownerName: string | null
  managerId: number | null
  managerName: string | null
  holdingsValue: number
  cash: number
  totalValue: number
  costBasis: number
  unrealizedPnl: number
  unrealizedPnlPct: number | null
  holdingsCount: number
  storedTotalValue: number | null
  storedValueMismatch: boolean
  createdAt: string | null
  openAlerts: number
}

export interface HoldingView {
  holdingId: number
  assetId: number
  ticker: string
  assetName: string
  assetType: string
  quantity: number
  averagePrice: number | null
  currentPrice: number
  marketValue: number
  costBasis: number | null
  unrealizedPnl: number | null
  returnPct: number | null
  weightPct: number | null
}

export interface AllocationSlice {
  label: string
  value: number
  weightPct: number
}

export interface PortfolioDetail {
  summary: PortfolioSummary
  holdings: HoldingView[]
  allocationByAsset: AllocationSlice[]
  allocationByType: AllocationSlice[]
  realizedPnl: number
  netContributions: number
  dataNotes: string[]
}

export interface TradeView {
  id: number
  portfolioId: number
  portfolioName: string
  type: 'BUY' | 'SELL'
  assetId: number
  ticker: string
  assetName: string
  quantity: number
  price: number
  amount: number
  realizedPnl: number | null
  date: string
  executedBy: string | null
  note: string | null
}

export interface CashMovementView {
  id: number
  type: 'DEPOSIT' | 'WITHDRAW'
  amount: number
  note: string | null
  createdAt: string
}

export interface PerformancePoint {
  date: string
  value: number
}

export interface AssetView {
  id: number
  name: string
  ticker: string
  assetType: string
  currentPrice: number
  priceHistoryPoints: number
}

export interface PricePoint {
  date: string
  close: number
}

export interface ImportResult {
  rowsRead: number
  rowsImported: number
  rowsSkipped: number
  errors: string[]
}

export interface BenchmarkView {
  id: number
  name: string
  ticker: string
  pricePoints: number
}

export type RequestType = 'BUY' | 'SELL' | 'DEPOSIT' | 'WITHDRAW'
export type RequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'

export interface RequestView {
  id: number
  portfolioId: number
  portfolioName: string
  clientId: number | null
  clientName: string | null
  type: RequestType
  assetId: number | null
  ticker: string | null
  assetName: string | null
  quantity: number | null
  amount: number | null
  estimatedValue: number | null
  note: string | null
  status: RequestStatus
  decidedBy: string | null
  decisionReason: string | null
  transactionId: number | null
  createdAt: string
  decidedAt: string | null
}

export interface NotificationView {
  id: number
  message: string
  read: boolean
  createdAt: string
  category: string | null
  link: string | null
}

export interface AuditView {
  id: number
  actorId: number | null
  actorName: string | null
  action: string
  entityType: string | null
  entityId: string | null
  details: string | null
  createdAt: string
}

export interface SettingView {
  key: string
  value: string | null
  description: string | null
  updatedAt: string
}

export interface CategoryView {
  name: string
  description: string | null
  active: boolean
}

export type Severity = 'LOW' | 'MEDIUM' | 'HIGH'

export interface LimitView {
  id: number
  portfolioId: number | null
  metric: string
  metricLabel: string
  threshold: number
  severity: Severity
  active: boolean
  scope: string
}

export interface MetricCheck {
  metric: string
  label: string
  value: number | null
  threshold: number | null
  severity: Severity | null
  status: 'OK' | 'BREACH' | 'NO_DATA' | 'NO_LIMIT'
  explanation: string
  recommendation: string | null
}

export interface RiskEvaluation {
  portfolioId: number
  portfolioName: string
  checks: MetricCheck[]
  riskScore: number | null
  riskLevel: string | null
  scoreNotes: string[]
  evaluatedAt: string
}

export interface AlertView {
  id: number
  portfolioId: number
  portfolioName: string
  metric: string
  metricLabel: string
  observedValue: number
  threshold: number
  severity: Severity
  message: string
  status: 'OPEN' | 'RESOLVED'
  createdAt: string
  lastCheckedAt: string
  resolvedAt: string | null
}

export interface AssessmentView {
  id: number
  riskScore: number
  riskLevel: string
  assessmentDate: string
}

export interface TargetView {
  assetId: number
  ticker: string
  assetName: string
  targetWeightPct: number | null
  currentWeightPct: number
  driftPct: number | null
}

export interface ProposedTrade {
  type: 'BUY' | 'SELL'
  assetId: number
  ticker: string
  quantity: number
  estimatedPrice: number
  estimatedAmount: number
}

export interface ProposalView {
  id: number
  portfolioId: number
  status: 'PROPOSED' | 'EXECUTED' | 'DISCARDED'
  trades: ProposedTrade[]
  beforeAllocation: string
  afterAllocation: string | null
  createdAt: string
  executedAt: string | null
}

export interface SeriesStats {
  from: string | null
  to: string | null
  observations: number
  returnsCount: number
  frequency: string | null
  periodsPerYear: number | null
  periodReturnPct: number | null
  annualizedVolatilityPct: number | null
  periodVolatilityPct: number | null
  maxDrawdownPct: number | null
  varPct: number | null
  varAmount: number | null
  varConfidence: number | null
  varHorizonPeriods: number | null
  sharpeRatio: number | null
  riskFreeRatePct: number | null
  beta: number | null
  benchmarkReturnPct: number | null
  excessReturnPct: number | null
  benchmarkName: string | null
  cashFlowAdjusted: boolean
  notes: string[]
}

export interface ContributionRow {
  assetId: number
  ticker: string
  assetName: string
  assetType: string
  returnPct: number | null
  pnl: number | null
  contributionPctPoints: number | null
  shareOfTotalPnlPct: number | null
  weightPct: number | null
}

export interface PortfolioAnalytics {
  portfolioId: number
  portfolioName: string
  asOf: string
  summary: PortfolioSummary
  allocationByAsset: AllocationSlice[]
  allocationByType: AllocationSlice[]
  hhi: number | null
  effectiveHoldings: number | null
  largestPositionPct: number | null
  series: SeriesStats
  values: PerformancePoint[]
  sincePurchase: ContributionRow[]
  periodContributionBasis: string | null
  periodContribution: ContributionRow[] | null
  bestByReturn: ContributionRow | null
  worstByReturn: ContributionRow | null
  topContributor: ContributionRow | null
  topDetractor: ContributionRow | null
  notes: string[]
}

export interface AssetPerformanceRow {
  assetId: number
  ticker: string
  assetName: string
  assetType: string
  currentPrice: number
  from: string | null
  to: string | null
  startPrice: number | null
  endPrice: number | null
  returnPct: number | null
  annualizedVolatilityPct: number | null
  maxDrawdownPct: number | null
  observations: number
  exposureValue: number
  exposureWeightPct: number | null
  status: string
}

export interface AssetAnalytics {
  from: string | null
  to: string | null
  rows: AssetPerformanceRow[]
  bestByReturn: AssetPerformanceRow | null
  worstByReturn: AssetPerformanceRow | null
  highestVolatility: AssetPerformanceRow | null
  largestExposure: AssetPerformanceRow | null
  notes: string[]
}

export interface PortfolioRank {
  portfolioId: number
  portfolioName: string
  ownerName: string | null
  totalValue: number
  unrealizedPnl: number
  unrealizedPnlPct: number | null
  periodReturnPct: number | null
  annualizedVolatilityPct: number | null
  sharpeRatio: number | null
  returnPerVolatility: number | null
  maxDrawdownPct: number | null
  hhi: number | null
  openAlerts: number
  observations: number
}

export interface Rankings {
  from: string | null
  to: string | null
  rows: PortfolioRank[]
  bestByReturn: PortfolioRank | null
  worstByReturn: PortfolioRank | null
  bestRiskAdjusted: PortfolioRank | null
  riskAdjustedMetric: string
  mostConcentrated: PortfolioRank | null
  breaches: AlertView[]
  notes: string[]
}

export interface AdminDashboard {
  totalUsers: number
  admins: number
  managers: number
  clients: number
  activeUsers: number
  portfolios: number
  assets: number
  aum: number
  pendingRequests: number
  openAlerts: number
  recentTrades: TradeView[]
  recentActivity: AuditView[]
  alerts: AlertView[]
  portfoliosNeedingReview: PortfolioSummary[]
  dataQuality: string[]
}

export interface ManagerDashboard {
  clients: number
  portfolios: number
  aum: number
  unrealizedPnl: number
  pendingRequests: number
  openAlerts: number
  topPortfolios: PortfolioRank[]
  pending: RequestView[]
  alerts: AlertView[]
  recentTrades: TradeView[]
  allocationByType: AllocationSlice[]
}

export interface ClientDashboard {
  portfolios: PortfolioSummary[]
  totalValue: number
  cash: number
  costBasis: number
  unrealizedPnl: number
  unrealizedPnlPct: number | null
  allocationByType: AllocationSlice[]
  holdings: HoldingView[]
  recentTrades: TradeView[]
  requests: RequestView[]
  alerts: AlertView[]
  managerName: string | null
}

export interface StatementData {
  portfolio: PortfolioDetail
  analytics: PortfolioAnalytics
  trades: TradeView[]
  cashMovements: CashMovementView[]
  generatedAt: string
  generatedFor: string
}
