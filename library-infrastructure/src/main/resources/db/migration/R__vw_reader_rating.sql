/*
    Изглед: рейтинг на читателите (лоялни и нелоялни).

    Точки = 100 – 20 × (брой закъснели заемания), но не по-малко от 0.
    Закъсняло е заемане, върнато след срока или невърнато и с изтекъл срок.
    Лоялен е читател с поне 60 точки.

    R__ (repeatable) скрипт: Flyway го изпълнява наново при всяка промяна на файла.
*/
CREATE OR REPLACE VIEW public.vw_reader_rating
AS
WITH stats AS (
    SELECT
        a.id         AS reader_id,
        a.full_name,
        a.email,
        COUNT(l.id)  AS total_loans,
        SUM(CASE WHEN l.id IS NOT NULL
                  AND COALESCE(l.returned_at, CURRENT_DATE) > l.due_date
                 THEN 1 ELSE 0 END) AS late_loans,
        SUM(CASE WHEN l.id IS NOT NULL AND l.returned_at IS NULL THEN 1 ELSE 0 END) AS active_loans
    FROM public.accounts a
    LEFT JOIN public.loans l ON l.reader_id = a.id
    WHERE a.user_role = 'READER'
      AND a.active = TRUE
    GROUP BY a.id, a.full_name, a.email
)
SELECT
    reader_id,
    full_name,
    email,
    total_loans,
    late_loans,
    active_loans,
    score,
    (score >= 60) AS loyal
FROM stats
CROSS JOIN LATERAL (SELECT CASE WHEN 100 - 20 * late_loans < 0 THEN 0 ELSE 100 - 20 * late_loans END AS score) s;
