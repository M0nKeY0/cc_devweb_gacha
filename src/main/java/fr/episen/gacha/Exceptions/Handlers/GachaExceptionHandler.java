package fr.episen.gacha.Exceptions.Handlers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import fr.episen.gacha.Exceptions.BannerNotActiveException;
import fr.episen.gacha.Exceptions.InsufficientGemsException;
import fr.episen.gacha.Exceptions.InvalidPullCountException;
import fr.episen.gacha.model.ErrorDTO;

// Q7 : traduit les exceptions métier du Gacha en réponses HTTP.
// @RestControllerAdvice : s'applique à tous les controllers, le service
// reste indépendant de HTTP. Même modèle que BannerExceptionHandler.
// Les codes et messages sont ceux définis dans api.yaml (Q4).
// (BannerNotFound -> 404 et Unauthorized -> 401 sont déjà gérés
//  dans BannerExceptionHandler et GlobalExceptionHandler.)
@RestControllerAdvice
public class GachaExceptionHandler {

  // Q7 : count différent de 1 ou 10 -> 400 Bad Request.
  @ExceptionHandler(InvalidPullCountException.class)
  public ResponseEntity<ErrorDTO> handleInvalidPullCount(InvalidPullCountException ex) {
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(new ErrorDTO(ex.getMessage(), "INVALID_PULL_COUNT"));
  }

  // Q7 : bannière inactive -> 409 Conflict (état du serveur incompatible).
  @ExceptionHandler(BannerNotActiveException.class)
  public ResponseEntity<ErrorDTO> handleBannerNotActive(BannerNotActiveException ex) {
    return ResponseEntity
        .status(HttpStatus.CONFLICT)
        .body(new ErrorDTO("Cette bannière n'est pas active", "INACTIVE_BANNER"));
  }

  // Q7 : pas assez de gemmes -> 409 Conflict.
  @ExceptionHandler(InsufficientGemsException.class)
  public ResponseEntity<ErrorDTO> handleInsufficientGems(InsufficientGemsException ex) {
    return ResponseEntity
        .status(HttpStatus.CONFLICT)
        .body(new ErrorDTO("Vous ne possédez pas assez de gemmes", "INSUFFICIENT_GEMS"));
  }
}
