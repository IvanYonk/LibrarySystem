-- Екземпляри от стари издания за архивиране.
CREATE OR REPLACE FUNCTION public.sp_archive_candidates(as_of DATE, years INTEGER)
RETURNS TABLE (
    copy_id BIGINT, inventory_number VARCHAR, book_title VARCHAR, publication_year INTEGER
)
LANGUAGE SQL STABLE AS $$
    SELECT c.id, c.inventory_number, b.title, b.publication_year
    FROM public.copies c
    JOIN public.books b ON b.id = c.book_id
    WHERE c.copy_state = 'AVAILABLE'
      AND EXTRACT(YEAR FROM as_of) - b.publication_year >= years
    ORDER BY b.publication_year, c.inventory_number;
$$;
