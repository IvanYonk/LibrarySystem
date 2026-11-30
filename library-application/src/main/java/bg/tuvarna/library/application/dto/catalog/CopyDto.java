package bg.tuvarna.library.application.dto.catalog;

import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.catalog.CopyState;

/** Екземпляр в справката за книги. */
public record CopyDto(Long id, Long bookId, String inventoryNumber, CopyState state, CopyCondition condition,
                      boolean onLoan) {
}
