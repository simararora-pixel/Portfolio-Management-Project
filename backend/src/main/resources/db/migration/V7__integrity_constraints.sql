-- V7: data-integrity rules. All existing rows already satisfy these
-- (checked against the supplied dump), so nothing is modified.
ALTER TABLE public.transactions ADD CONSTRAINT transactions_type_check CHECK (transaction_type IN ('BUY', 'SELL'));
ALTER TABLE public.transactions ADD CONSTRAINT transactions_quantity_check CHECK (quantity > 0);
ALTER TABLE public.transactions ADD CONSTRAINT transactions_price_check CHECK (price > 0);
ALTER TABLE public.holdings ADD CONSTRAINT holdings_quantity_check CHECK (quantity > 0);
ALTER TABLE public.holdings ADD CONSTRAINT holdings_portfolio_asset_key UNIQUE (portfolio_id, asset_id);
ALTER TABLE public.assets ADD CONSTRAINT assets_price_check CHECK (current_price > 0);
ALTER TABLE public.portfolios ADD CONSTRAINT portfolios_cash_check CHECK (available_cash >= 0);

CREATE INDEX IF NOT EXISTS idx_holdings_portfolio ON public.holdings(portfolio_id);
CREATE INDEX IF NOT EXISTS idx_transactions_portfolio ON public.transactions(portfolio_id, transaction_date);
CREATE INDEX IF NOT EXISTS idx_performance_portfolio ON public.portfolio_performance(portfolio_id, performance_date);
CREATE INDEX IF NOT EXISTS idx_portfolios_user ON public.portfolios(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON public.notifications(user_id, is_read);
