-- V4: investment request workflow, cash movements, audit trail.

-- Who executed a trade and why (nullable, so the 0 existing rows are unaffected).
ALTER TABLE public.transactions ADD COLUMN executed_by integer REFERENCES public.users(user_id);
ALTER TABLE public.transactions ADD COLUMN note varchar(255);
-- Profit/loss locked in by a SELL (average-cost method). NULL for BUY.
ALTER TABLE public.transactions ADD COLUMN realized_pnl numeric(15,2);

CREATE TABLE public.cash_movements (
    movement_id   serial PRIMARY KEY,
    portfolio_id  integer NOT NULL REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE,
    movement_type varchar(10) NOT NULL CHECK (movement_type IN ('DEPOSIT', 'WITHDRAW')),
    amount        numeric(15,2) NOT NULL CHECK (amount > 0),
    note          varchar(255),
    created_by    integer REFERENCES public.users(user_id),
    created_at    timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_cash_portfolio ON public.cash_movements(portfolio_id, created_at);

CREATE TABLE public.investment_requests (
    request_id      serial PRIMARY KEY,
    portfolio_id    integer NOT NULL REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE,
    requested_by    integer NOT NULL REFERENCES public.users(user_id),
    request_type    varchar(10) NOT NULL CHECK (request_type IN ('BUY', 'SELL', 'DEPOSIT', 'WITHDRAW')),
    asset_id        integer REFERENCES public.assets(asset_id),
    quantity        integer CHECK (quantity > 0),
    amount          numeric(15,2) CHECK (amount > 0),
    client_note     text,
    status          varchar(10) NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    decided_by      integer REFERENCES public.users(user_id),
    decision_reason text,
    transaction_id  integer REFERENCES public.transactions(transaction_id),
    movement_id     integer REFERENCES public.cash_movements(movement_id),
    created_at      timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at      timestamp without time zone,
    CONSTRAINT investment_requests_shape CHECK (
        (request_type IN ('BUY', 'SELL') AND asset_id IS NOT NULL AND quantity IS NOT NULL)
        OR (request_type IN ('DEPOSIT', 'WITHDRAW') AND amount IS NOT NULL)
    )
);
CREATE INDEX idx_requests_portfolio ON public.investment_requests(portfolio_id, status);

CREATE TABLE public.audit_log (
    audit_id    bigserial PRIMARY KEY,
    actor_id    integer REFERENCES public.users(user_id) ON DELETE SET NULL,
    action      varchar(60) NOT NULL,
    entity_type varchar(40),
    entity_id   varchar(40),
    details     text,
    created_at  timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_audit_created ON public.audit_log(created_at DESC);
