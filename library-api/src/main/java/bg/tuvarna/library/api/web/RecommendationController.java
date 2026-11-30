package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.RecommendationResultDto;
import bg.tuvarna.library.application.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** AI препоръки за книги. */
@RestController
@RequestMapping("/api/recommendations")
@Tag(name = "AI препоръки", description = "Naive Bayes класификатор на жанрове и препоръки")
public class RecommendationController {

    private final RecommendationService recommendations;

    public RecommendationController(RecommendationService recommendations) {
        this.recommendations = recommendations;
    }

    @GetMapping
    @Operation(summary = "Препоръки по въведени интереси или (ако са празни) по историята на заеманията")
    public RecommendationResultDto recommend(Actor actor, @RequestParam(required = false) String query) {
        return recommendations.recommend(actor, query);
    }

    @GetMapping("/model")
    @Operation(summary = "Информация за обучения модел и оценката му (accuracy, macro F1)")
    public ModelInfoDto model() {
        return recommendations.modelInfo();
    }

    @PostMapping("/model/retrain")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Преобучаване на модела с текущия каталог")
    public ModelInfoDto retrain(Actor actor) {
        return recommendations.retrain(actor);
    }
}
