/*
    Изглед: обобщение на библиотечния фонд по състояние на екземплярите.
    „Свободни“ са годните (не бракувани и не повредени) и незаети екземпляри.
*/
CREATE OR REPLACE VIEW public.vw_inventory_summary
AS
SELECT
    (SELECT COUNT(*) FROM public.books)                                                           AS books,
    COUNT(c.id)                                                                                AS copies,
    COALESCE(SUM(CASE WHEN c.copy_state <> 'DISCARDED' AND c.copy_condition <> 'DAMAGED'
                       AND l.id IS NULL THEN 1 ELSE 0 END), 0)                                 AS available,
    COALESCE(SUM(CASE WHEN l.id IS NOT NULL THEN 1 ELSE 0 END), 0)                             AS on_loan,
    COALESCE(SUM(CASE WHEN c.copy_state = 'ARCHIVED' THEN 1 ELSE 0 END), 0)                   AS archived,
    COALESCE(SUM(CASE WHEN c.copy_state = 'DISCARDED' THEN 1 ELSE 0 END), 0)                  AS discarded,
    COALESCE(SUM(CASE WHEN c.copy_state <> 'DISCARDED'
                       AND c.copy_condition = 'DAMAGED' THEN 1 ELSE 0 END), 0)                AS damaged
FROM public.copies c
LEFT JOIN public.loans l ON l.copy_id = c.id AND l.returned_at IS NULL;
