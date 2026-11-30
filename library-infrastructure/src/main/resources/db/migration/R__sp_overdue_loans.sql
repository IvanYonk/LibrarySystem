/*
    Съхранена процедура: невърнати книги с изтекъл срок към дадена дата.
    Ползва се от справката „Просрочени“ и от автоматичните известия.

    Пример в SSMS:  EXEC dbo.sp_overdue_loans @as_of = '2026-12-31';
*/
CREATE OR ALTER PROCEDURE dbo.sp_overdue_loans
    @as_of DATE
AS
BEGIN
    SET NOCOUNT ON;

    SELECT
        l.id                                  AS loan_id,
        a.id                                  AS reader_id,
        a.full_name                           AS reader_name,
        b.title                               AS book_title,
        c.inventory_number,
        l.due_date,
        DATEDIFF(DAY, l.due_date, @as_of)     AS days_overdue
    FROM dbo.loans l
    JOIN dbo.copies   c ON c.id = l.copy_id
    JOIN dbo.books    b ON b.id = c.book_id
    JOIN dbo.accounts a ON a.id = l.reader_id
    WHERE l.returned_at IS NULL
      AND l.due_date < @as_of
    ORDER BY l.due_date, l.id;
END
GO
