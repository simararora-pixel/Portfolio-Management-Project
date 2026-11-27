-- V6: configurable risk limits, de-duplicated risk alerts, target allocations,
-- rebalancing proposals, and extra (nullable) notification fields.

CREATE TABLE public.risk_limits (
    limit_id     serial PRIMARY KEY,
    portfolio_id integer REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE, -- NULL = platform default
    metric       varchar(40) NOT NULL CHECK (metric IN (
                    'MAX_SINGLE_ASSET_WEIGHT_PCT', 'MAX_ASSET_TYPE_WEIGHT_PCT', 'MAX_HHI',
                    'MAX_DRAWDOWN_PCT', 'MAX_VOLATILITY_ANNUAL_PCT', 'MAX_VAR_PCT', 'MIN_CASH_PCT')),
    threshold    numeric(12,4) NOT NULL,
    severity     varchar(10) NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),
    is_active    boolean NOT NULL DEFAULT true,
    created_by   integer REFERENCES public.users(user_id),
    created_at   timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_risk_limit_portfolio ON public.risk_limits(portfolio_id, metric) WHERE portfolio_id IS NOT NULL;
CREATE UNIQUE INDEX uq_risk_limit_global ON public.risk_limits(metric) WHERE portfolio_id IS NULL;

-- Platform defaults. These are policy settings, not market data: tune them in the Admin portal.
INSERT INTO public.risk_limits (portfolio_id, metric, threshold, severity) VALUES
 (NULL, 'MAX_SINGLE_ASSET_WEIGHT_PCT', 25,   'MEDIUM'),
 (NULL, 'MAX_ASSET_TYPE_WEIGHT_PCT',   80,   'LOW'),
 (NULL, 'MAX_HHI',                     0.25, 'MEDIUM'),
 (NULL, 'MAX_DRAWDOWN_PCT',            15,   'HIGH'),
 (NULL, 'MAX_VOLATILITY_ANNUAL_PCT',   25,   'MEDIUM'),
 (NULL, 'MAX_VAR_PCT',                 5,    'HIGH');

CREATE TABLE public.risk_alerts (
    alert_id        serial PRIMARY KEY,
    portfolio_id    integer NOT NULL REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE,
    metric          varchar(40) NOT NULL,
    observed_value  numeric(14,4) NOT NULL,
    threshold       numeric(12,4) NOT NULL,
    severity        varchar(10) NOT NULL,
    message         text NOT NULL,
    status          varchar(10) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    created_at      timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_checked_at timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at     timestamp without time zone
);
-- At most ONE open alert per portfolio+metric: this is what prevents repeated alerts.
CREATE UNIQUE INDEX uq_open_alert ON public.risk_alerts(portfolio_id, metric) WHERE status = 'OPEN';

CREATE TABLE public.target_allocations (
    portfolio_id      integer NOT NULL REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE,
    asset_id          integer NOT NULL REFERENCES public.assets(asset_id),
    target_weight_pct numeric(6,2) NOT NULL CHECK (target_weight_pct >= 0 AND target_weight_pct <= 100),
    updated_by        integer REFERENCES public.users(user_id),
    updated_at        timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (portfolio_id, asset_id)
);

CREATE TABLE public.rebalance_proposals (
    proposal_id      serial PRIMARY KEY,
    portfolio_id     integer NOT NULL REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE,
    created_by       integer REFERENCES public.users(user_id),
    status           varchar(10) NOT NULL DEFAULT 'PROPOSED' CHECK (status IN ('PROPOSED', 'EXECUTED', 'DISCARDED')),
    trades_summary   text NOT NULL,
    before_allocation text NOT NULL,
    after_allocation  text,
    created_at       timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    executed_at      timestamp without time zone
);

ALTER TABLE public.notifications ADD COLUMN category varchar(30);
ALTER TABLE public.notifications ADD COLUMN link varchar(200);
