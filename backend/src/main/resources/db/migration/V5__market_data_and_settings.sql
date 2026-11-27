-- V5: price history, benchmarks, application settings, asset categories.
-- No prices are inserted here: history must be imported from a real source
-- (CSV upload in the Admin portal). Analytics report "insufficient data" until then.

CREATE TABLE public.asset_prices (
    asset_id    integer NOT NULL REFERENCES public.assets(asset_id) ON DELETE CASCADE,
    price_date  date NOT NULL,
    close_price numeric(15,2) NOT NULL CHECK (close_price > 0),
    source      varchar(60),
    PRIMARY KEY (asset_id, price_date)
);

CREATE TABLE public.benchmarks (
    benchmark_id serial PRIMARY KEY,
    name         varchar(100) NOT NULL,
    ticker       varchar(30) NOT NULL UNIQUE
);
-- Definition only (no values). Prices are imported like asset prices.
INSERT INTO public.benchmarks (name, ticker) VALUES ('NIFTY 50', 'NIFTY50');

CREATE TABLE public.benchmark_prices (
    benchmark_id integer NOT NULL REFERENCES public.benchmarks(benchmark_id) ON DELETE CASCADE,
    price_date   date NOT NULL,
    close_value  numeric(15,2) NOT NULL CHECK (close_value > 0),
    source       varchar(60),
    PRIMARY KEY (benchmark_id, price_date)
);

CREATE TABLE public.app_settings (
    setting_key   varchar(60) PRIMARY KEY,
    setting_value varchar(200),
    description   text,
    updated_by    integer REFERENCES public.users(user_id),
    updated_at    timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO public.app_settings (setting_key, setting_value, description) VALUES
 ('risk_free_rate_annual_pct', NULL,  'Annual risk-free rate in % (e.g. current 91-day T-bill yield). Sharpe ratio is not shown until this is set.'),
 ('var_confidence',            '0.95','Confidence level for historical Value at Risk (0.90 - 0.99).'),
 ('var_horizon_periods',       '1',   'VaR horizon in number of observation periods (scaled by square root of time).'),
 ('min_observations_var',      '20',  'Minimum number of returns required before VaR is calculated.'),
 ('min_observations_volatility','3',  'Minimum number of returns required before volatility / Sharpe are calculated.'),
 ('default_benchmark_id',      '1',   'Benchmark used for comparisons (benchmarks.benchmark_id).'),
 ('trading_enabled',           'true','Master switch for simulated trading.');

CREATE TABLE public.asset_categories (
    category_name varchar(50) PRIMARY KEY,
    description   varchar(200),
    is_active     boolean NOT NULL DEFAULT true
);
INSERT INTO public.asset_categories (category_name, description) VALUES
 ('Equity',      'Listed company shares'),
 ('Gold',        'Gold / Sovereign Gold Bonds / Gold ETFs'),
 ('Mutual Fund', 'Mutual fund units'),
 ('ETF',         'Exchange traded funds'),
 ('Bond',        'Government and corporate bonds');
