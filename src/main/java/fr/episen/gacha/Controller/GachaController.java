package fr.episen.gacha.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import fr.episen.gacha.Service.CurrentUserService;
import fr.episen.gacha.Service.GachaService;
import fr.episen.gacha.api.GachaApi;
import fr.episen.gacha.model.PullRequestDTO;
import fr.episen.gacha.model.PullResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

// Q5 : controller du Gacha.
// - implements GachaApi : interface générée depuis api.yaml (tags: [Gacha]).
//   Les annotations HTTP (@PostMapping, @PathVariable, @RequestBody...) sont
//   déjà dans l'interface : le controller n'a qu'à fournir le corps.
// - Aucune logique métier ici : on récupère l'utilisateur et on délègue au service.
@RestController
@RequiredArgsConstructor // Q5 : injection par constructeur des champs final
public class GachaController implements GachaApi {

  private final GachaService gachaService;
  // Q5 : donne l'id du joueur à partir du jeton JWT de la requête.
  private final CurrentUserService currentUserService;

  // Q5 : POST /banners/{bannerId}/pull
  @Override
  public ResponseEntity<PullResponseDTO> bannersBannerIdPullPost(
      @NotNull @Min(1) Long bannerId,
      @Valid PullRequestDTO pullRequestDTO) {

    Long userId = currentUserService.getUserId();

    // Q5 : le générateur transforme l'enum [1, 10] du YAML en CountEnum ;
    // getValue() redonne l'entier. Un count hors enum (ex. 5) est refusé
    // dès la lecture du JSON par Spring -> 400.
    int count = pullRequestDTO.getCount().getValue();

    // Q5 : 200 OK + PullResponse, comme décrit dans l'API (Q3).
    return ResponseEntity.ok(gachaService.pull(userId, bannerId, count));
  }
}
