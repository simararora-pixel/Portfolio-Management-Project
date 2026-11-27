-- V1: the ORIGINAL portfomax schema + sample data, exactly as supplied.
-- On the existing database this file is NOT executed: Flyway baselines at
-- version 1 and only applies V2+. It only runs on a brand-new empty database
-- (e.g. a teammate setting up from scratch or Docker).


CREATE TABLE public.assets (
    asset_id integer NOT NULL,
    asset_name character varying(150) NOT NULL,
    ticker character varying(30) NOT NULL,
    asset_type character varying(50) NOT NULL,
    current_price numeric(15,2) NOT NULL
);

CREATE SEQUENCE public.assets_asset_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.assets_asset_id_seq OWNED BY public.assets.asset_id;

CREATE TABLE public.holdings (
    holding_id integer NOT NULL,
    portfolio_id integer,
    asset_id integer,
    quantity integer NOT NULL,
    average_price numeric(15,2),
    current_value numeric(15,2),
    return_percentage numeric(8,2)
);

CREATE SEQUENCE public.holdings_holding_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.holdings_holding_id_seq OWNED BY public.holdings.holding_id;

CREATE TABLE public.notifications (
    notification_id integer NOT NULL,
    user_id integer,
    message text NOT NULL,
    is_read boolean DEFAULT false,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

CREATE SEQUENCE public.notifications_notification_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.notifications_notification_id_seq OWNED BY public.notifications.notification_id;

CREATE TABLE public.portfolio_performance (
    performance_id integer NOT NULL,
    portfolio_id integer,
    performance_date date NOT NULL,
    portfolio_value numeric(15,2) NOT NULL
);

CREATE SEQUENCE public.portfolio_performance_performance_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.portfolio_performance_performance_id_seq OWNED BY public.portfolio_performance.performance_id;

CREATE TABLE public.portfolios (
    portfolio_id integer NOT NULL,
    user_id integer,
    portfolio_name character varying(100) NOT NULL,
    total_value numeric(15,2) DEFAULT 0,
    available_cash numeric(15,2) DEFAULT 0,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

CREATE SEQUENCE public.portfolios_portfolio_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.portfolios_portfolio_id_seq OWNED BY public.portfolios.portfolio_id;

CREATE TABLE public.risk_assessments (
    risk_id integer NOT NULL,
    portfolio_id integer,
    risk_score integer,
    risk_level character varying(30),
    assessment_date date DEFAULT CURRENT_DATE,
    CONSTRAINT risk_assessments_risk_score_check CHECK (((risk_score >= 0) AND (risk_score <= 100)))
);

CREATE SEQUENCE public.risk_assessments_risk_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.risk_assessments_risk_id_seq OWNED BY public.risk_assessments.risk_id;

CREATE TABLE public.transactions (
    transaction_id integer NOT NULL,
    portfolio_id integer,
    asset_id integer,
    transaction_type character varying(20) NOT NULL,
    quantity integer NOT NULL,
    price numeric(15,2) NOT NULL,
    transaction_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

CREATE SEQUENCE public.transactions_transaction_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.transactions_transaction_id_seq OWNED BY public.transactions.transaction_id;

CREATE TABLE public.users (
    user_id integer NOT NULL,
    name character varying(100) NOT NULL,
    email character varying(150) NOT NULL,
    role character varying(50) DEFAULT 'Portfolio Manager'::character varying,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);

CREATE SEQUENCE public.users_user_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.users_user_id_seq OWNED BY public.users.user_id;

ALTER TABLE ONLY public.assets ALTER COLUMN asset_id SET DEFAULT nextval('public.assets_asset_id_seq'::regclass);

ALTER TABLE ONLY public.holdings ALTER COLUMN holding_id SET DEFAULT nextval('public.holdings_holding_id_seq'::regclass);

ALTER TABLE ONLY public.notifications ALTER COLUMN notification_id SET DEFAULT nextval('public.notifications_notification_id_seq'::regclass);

ALTER TABLE ONLY public.portfolio_performance ALTER COLUMN performance_id SET DEFAULT nextval('public.portfolio_performance_performance_id_seq'::regclass);

ALTER TABLE ONLY public.portfolios ALTER COLUMN portfolio_id SET DEFAULT nextval('public.portfolios_portfolio_id_seq'::regclass);

ALTER TABLE ONLY public.risk_assessments ALTER COLUMN risk_id SET DEFAULT nextval('public.risk_assessments_risk_id_seq'::regclass);

ALTER TABLE ONLY public.transactions ALTER COLUMN transaction_id SET DEFAULT nextval('public.transactions_transaction_id_seq'::regclass);

ALTER TABLE ONLY public.users ALTER COLUMN user_id SET DEFAULT nextval('public.users_user_id_seq'::regclass);

INSERT INTO public.assets VALUES (1, 'Reliance Industries', 'RELIANCE', 'Equity', 2650.00);
INSERT INTO public.assets VALUES (2, 'Tata Consultancy Services', 'TCS', 'Equity', 3450.00);
INSERT INTO public.assets VALUES (3, 'Infosys', 'INFY', 'Equity', 1620.00);
INSERT INTO public.assets VALUES (4, 'HDFC Bank', 'HDFCBANK', 'Equity', 1720.00);

INSERT INTO public.holdings VALUES (1, 1, 1, 20, 2445.00, 53000.00, 8.40);
INSERT INTO public.holdings VALUES (2, 1, 2, 10, 3249.00, 34500.00, 6.20);
INSERT INTO public.holdings VALUES (3, 1, 3, 15, 1546.00, 24300.00, 4.80);
INSERT INTO public.holdings VALUES (4, 1, 4, 25, 1659.00, 43000.00, 3.70);

INSERT INTO public.portfolio_performance VALUES (1, 1, '2026-04-01', 1080000.00);
INSERT INTO public.portfolio_performance VALUES (2, 1, '2026-05-01', 1120000.00);
INSERT INTO public.portfolio_performance VALUES (3, 1, '2026-06-01', 1100000.00);
INSERT INTO public.portfolio_performance VALUES (4, 1, '2026-07-01', 1160000.00);
INSERT INTO public.portfolio_performance VALUES (5, 1, '2026-08-01', 1200000.00);
INSERT INTO public.portfolio_performance VALUES (6, 1, '2026-09-01', 1245000.00);

INSERT INTO public.portfolios VALUES (1, 1, 'Main Portfolio', 1245000.00, 125000.00, '2026-09-14 23:29:42.150022');

INSERT INTO public.risk_assessments VALUES (1, 1, 24, 'Moderate', '2026-09-14');

INSERT INTO public.users VALUES (1, 'Portfolio Manager', 'manager@portfomax.com', 'Administrator', '2026-09-14 23:29:42.150022');

SELECT pg_catalog.setval('public.assets_asset_id_seq', 4, true);

SELECT pg_catalog.setval('public.holdings_holding_id_seq', 4, true);

SELECT pg_catalog.setval('public.notifications_notification_id_seq', 1, false);

SELECT pg_catalog.setval('public.portfolio_performance_performance_id_seq', 6, true);

SELECT pg_catalog.setval('public.portfolios_portfolio_id_seq', 1, true);

SELECT pg_catalog.setval('public.risk_assessments_risk_id_seq', 1, true);

SELECT pg_catalog.setval('public.transactions_transaction_id_seq', 1, false);

SELECT pg_catalog.setval('public.users_user_id_seq', 1, true);

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_pkey PRIMARY KEY (asset_id);

ALTER TABLE ONLY public.assets
    ADD CONSTRAINT assets_ticker_key UNIQUE (ticker);

ALTER TABLE ONLY public.holdings
    ADD CONSTRAINT holdings_pkey PRIMARY KEY (holding_id);

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (notification_id);

ALTER TABLE ONLY public.portfolio_performance
    ADD CONSTRAINT portfolio_performance_pkey PRIMARY KEY (performance_id);

ALTER TABLE ONLY public.portfolios
    ADD CONSTRAINT portfolios_pkey PRIMARY KEY (portfolio_id);

ALTER TABLE ONLY public.risk_assessments
    ADD CONSTRAINT risk_assessments_pkey PRIMARY KEY (risk_id);

ALTER TABLE ONLY public.transactions
    ADD CONSTRAINT transactions_pkey PRIMARY KEY (transaction_id);

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);

ALTER TABLE ONLY public.holdings
    ADD CONSTRAINT holdings_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);

ALTER TABLE ONLY public.holdings
    ADD CONSTRAINT holdings_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.portfolio_performance
    ADD CONSTRAINT portfolio_performance_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.portfolios
    ADD CONSTRAINT portfolios_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(user_id);

ALTER TABLE ONLY public.risk_assessments
    ADD CONSTRAINT risk_assessments_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE;

ALTER TABLE ONLY public.transactions
    ADD CONSTRAINT transactions_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES public.assets(asset_id);

ALTER TABLE ONLY public.transactions
    ADD CONSTRAINT transactions_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES public.portfolios(portfolio_id) ON DELETE CASCADE;

