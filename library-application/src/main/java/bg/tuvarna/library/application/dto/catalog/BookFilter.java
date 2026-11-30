package bg.tuvarna.library.application.dto.catalog;

import bg.tuvarna.library.domain.catalog.CopyState;

/**
 * Филтър за справката за книги.
 *
 * @param query     търсене в заглавие, автор или инвентарен номер
 * @param genre     точен жанр
 * @param copyState само книги с поне един екземпляр в това състояние
 */
public record BookFilter(String query, String genre, CopyState copyState) {

    public static BookFilter all() {
        return new BookFilter(null, null, null);
    }
}
