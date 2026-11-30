package bg.tuvarna.library.application.dto.catalog;

import bg.tuvarna.library.domain.catalog.CopyCondition;
import jakarta.validation.constraints.NotNull;

/** Ново физическо състояние на екземпляр (при преглед или връщане). */
public record ConditionRequest(@NotNull CopyCondition condition) {
}
