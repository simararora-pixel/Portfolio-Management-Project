-- =====================================================================
-- OPTIONAL. Review before running. FinVest never runs this automatically.
--
-- Problem: the sample data is internally inconsistent.
--   holdings x current prices + cash = 1,54,800 + 1,25,000 = 2,79,800
--   but portfolios.total_value      = 12,45,000
--   and the 6 portfolio_performance rows run from 10.8 L to 12.45 L.
--
-- FinVest always shows the recomputed 2,79,800, so the app is correct either
-- way. But analytics built on those 6 history rows describe a portfolio
-- that doesn't match the holdings.
--
-- Take a backup first:
--   pg_dump -U postgres -d portfomax -f portfomax_backup.sql
-- =====================================================================
BEGIN;

-- 1) Make the cached total match reality (the app also does this on the next trade).
UPDATE public.portfolios SET total_value = 279800.00 WHERE portfolio_id = 1 AND total_value = 1245000.00;

-- 2) Choose ONE of the following for the history, or leave it as is:
--   (a) Keep it. Analytics stay internally consistent (smooth 10.8L -> 12.45L), but the
--       first new snapshot will show a ~77% "drop". FinVest warns before recording it.
--   (b) Remove it, then build fresh history with "Record snapshot" over the coming days:
-- DELETE FROM public.portfolio_performance WHERE portfolio_id = 1;

COMMIT;
