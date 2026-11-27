-- V3: which manager looks after which client, and client investment profiles.
CREATE TABLE public.client_manager_assignments (
    client_id   integer PRIMARY KEY REFERENCES public.users(user_id) ON DELETE CASCADE,
    manager_id  integer NOT NULL REFERENCES public.users(user_id),
    assigned_by integer REFERENCES public.users(user_id),
    assigned_at timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_cma_manager ON public.client_manager_assignments(manager_id);

CREATE TABLE public.client_profiles (
    user_id                  integer PRIMARY KEY REFERENCES public.users(user_id) ON DELETE CASCADE,
    risk_profile             varchar(20) CHECK (risk_profile IN ('Conservative', 'Moderate', 'Aggressive')),
    investment_objective     varchar(200),
    investment_horizon_years integer CHECK (investment_horizon_years BETWEEN 0 AND 60),
    constraints_note         text,
    manager_notes            text,
    updated_at               timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
