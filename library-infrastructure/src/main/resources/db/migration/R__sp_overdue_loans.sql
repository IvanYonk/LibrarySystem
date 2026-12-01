-- Невърнати книги с изтекъл срок към дадена дата.
CREATE OR REPLACE FUNCTION public.sp_overdue_loans(as_of DATE)
RETURNS TABLE (
    loan_id BIGINT, reader_id BIGINT, reader_name VARCHAR,
    book_title VARCHAR, inventory_number VARCHAR, due_date DATE, days_overdue INTEGER
)
LANGUAGE SQL STABLE AS $$
    SELECT l.id, a.id, a.full_name, b.title, c.inventory_number,
           l.due_date, as_of - l.due_date
    FROM public.loans l
    JOIN public.copies c ON c.id = l.copy_id
    JOIN public.books b ON b.id = c.book_id
    JOIN public.accounts a ON a.id = l.reader_id
    WHERE l.returned_at IS NULL AND l.due_date < as_of
    ORDER BY l.due_date, l.id;
$$;
