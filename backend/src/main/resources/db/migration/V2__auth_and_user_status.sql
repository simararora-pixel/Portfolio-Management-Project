-- V2: login support. ADDITIVE ONLY: no existing column or row is changed.
-- password_hash starts NULL for existing users; the app gives them the
-- FINVEST_BOOTSTRAP_PASSWORD on first start (BCrypt-hashed), see README.
ALTER TABLE public.users ADD COLUMN password_hash varchar(100);
ALTER TABLE public.users ADD COLUMN is_active boolean NOT NULL DEFAULT true;
ALTER TABLE public.users ADD COLUMN last_login_at timestamp without time zone;
ALTER TABLE public.users ADD COLUMN phone varchar(20);

-- The three roles. Values match the existing data ('Administrator') and the
-- existing column default ('Portfolio Manager').
ALTER TABLE public.users ADD CONSTRAINT users_role_check
    CHECK (role IN ('Administrator', 'Portfolio Manager', 'Client'));
