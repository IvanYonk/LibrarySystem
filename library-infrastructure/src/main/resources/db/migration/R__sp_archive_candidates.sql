/*
    Съхранена процедура: екземпляри от стари издания, които още са в основния фонд
    и трябва да бъдат архивирани (след това се ползват само в читалня).

    Пример в SSMS:  EXEC dbo.sp_archive_candidates @as_of = '2026-11-30', @years = 20;
*/
CREATE OR ALTER PROCEDURE dbo.sp_archive_candidates
    @as_of DATE,
    @years INT
AS
BEGIN
    SET NOCOUNT ON;

    SELECT
        c.id               AS copy_id,
        c.inventory_number,
        b.title            AS book_title,
        b.publication_year
    FROM dbo.copies c
    JOIN dbo.books  b ON b.id = c.book_id
    WHERE c.copy_state = N'AVAILABLE'
      AND YEAR(@as_of) - b.publication_year >= @years
    ORDER BY b.publication_year, c.inventory_number;
END
GO
