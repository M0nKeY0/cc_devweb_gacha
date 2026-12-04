package fr.episen.gacha.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.episen.gacha.Entities.Banner;
import fr.episen.gacha.Entities.Character;
import fr.episen.gacha.Entities.InventoryItem;
import fr.episen.gacha.Entities.Mappers.PullInteractionMapper;
import fr.episen.gacha.Entities.PullHistory;
import fr.episen.gacha.Entities.PullResult;
import fr.episen.gacha.Entities.UserProfile;
// Q6 : exceptions métier levées par les validations
import fr.episen.gacha.Exceptions.BannerNotActiveException;
import fr.episen.gacha.Exceptions.BannerNotFoundException;
import fr.episen.gacha.Exceptions.InsufficientGemsException;
import fr.episen.gacha.Exceptions.InvalidPullCountException;
import fr.episen.gacha.Exceptions.UserProfileNotFoundException;
import fr.episen.gacha.Repository.BannerRepository;
import fr.episen.gacha.Repository.InventoryItemRepository;
import fr.episen.gacha.Repository.PullHistoryRepository;
import fr.episen.gacha.Repository.UserProfileRepository;
import fr.episen.gacha.model.PullResponseDTO;
import lombok.RequiredArgsConstructor;

/**
 * GachaService
 */
@RequiredArgsConstructor
@Service
public class GachaService {

  // Q12 : repositories nécessaires au tirage.
  // ⚠️ L'ordre des champs = l'ordre du constructeur généré par Lombok,
  // il doit correspondre à celui utilisé dans GachaServiceTest.
  private final UserProfileRepository userpRepository;
  private final BannerRepository bannerRepository;
  private final InventoryItemRepository inventoryRepository; // Q11 : l'inventaire
  private final PullHistoryRepository pullHistoryRepository;
  private final CharacterDrawStrategy drawStrategy;
  private final PullInteractionMapper pullMapper;
  private final Clock clock;

  // Q6 : seules valeurs de count autorisées par l'API (schéma PullRequest : enum [1, 10]).
  // Constante -> une seule source de vérité, facile à faire évoluer (cf. Q17 : 100, 1000...).
  private static final Set<Integer> ALLOWED_PULL_COUNTS = Set.of(1, 10);

  // Q12 : assemble tout le tirage.
  // @Transactional : tout ou rien. Si une étape échoue (exception), la base
  // est remise dans son état initial (gemmes, inventaire, historique).
  // Ordre : on VALIDE tout d'abord, puis on MODIFIE -> aucune écriture si refus.
  @Transactional
  public PullResponseDTO pull(Long userId, Long bannerId, int count) {

    // 1) Q6 : count valide ? (avant tout accès à la base)
    validatePullCount(count);

    // 2) Q12 : chargement des entités, sinon exception -> 409 / 404
    UserProfile userp = userpRepository.findById(userId)
        .orElseThrow(UserProfileNotFoundException::new);
    Banner banner = bannerRepository.findById(bannerId)
        .orElseThrow(BannerNotFoundException::new);

    // 3) Q6 : bannière active et gemmes suffisantes ?
    validateBanner(banner);
    int cost = banner.getCostPerPull() * count;
    validateGems(userp, cost);

    // 4) Q12 : débit des gemmes, sauvegardé AVANT l'historique
    // (vérifié par le test shouldSaveUserProfileBeforeHistory).
    userp.setGems(userp.getGems() - cost);
    userpRepository.save(userp);

    // 5) Q12 : heure du tirage via la Clock injectée (fixable dans les tests).
    // Une seule heure pour toute la série de tirages.
    OffsetDateTime pulledAt = OffsetDateTime.now(clock);

    // 6) Q12 : count tirages ; chacun met à jour l'inventaire (performPull)
    // et crée une ligne d'historique.
    // (Boucle simple plutôt qu'un stream : il y a des effets de bord / écritures en base.)
    List<PullResult> results = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      PullResult result = performPull(userp, banner);
      saveHistory(userp, banner, result.character(), pulledAt);
      results.add(result);
    }

    // 7) Q12 : entités -> DTO de réponse via le mapper (le controller ne voit pas les entités).
    return pullMapper.toResponse(
        banner.getId(),
        count,
        cost,
        userp.getGems(),
        pulledAt,
        results);
  }

  // Q6 : count doit valoir 1 ou 10, sinon InvalidPullCountException (-> 400 en Q7).
  private void validatePullCount(int count) {
    if (!ALLOWED_PULL_COUNTS.contains(count)) {
      throw new InvalidPullCountException();
    }
  }

  // Q6 : la bannière doit être active (enabled + startsAt <= maintenant < endsAt).
  // On réutilise Banner.isActive(clock) au lieu de recoder la règle,
  // et on passe la Clock injectée pour que les tests puissent fixer l'heure.
  // Sinon BannerNotActiveException (-> 409 INACTIVE_BANNER en Q7).
  private void validateBanner(Banner banner) {
    if (!banner.isActive(clock)) {
      throw new BannerNotActiveException();
    }
  }

  // Q6 : le joueur doit avoir au moins "cost" gemmes (cost = costPerPull * count).
  // Sinon InsufficientGemsException (-> 409 INSUFFICIENT_GEMS en Q7).
  // On vérifie seulement : on ne retire PAS les gemmes ici (rôle de pull, Q12).
  private void validateGems(UserProfile userp, int cost) {
    if (userp.getGems() < cost) {
      throw new InsufficientGemsException();
    }
  }

  // Q10 : exactement UN tirage.
  // Le hasard est délégué à CharacterDrawStrategy (pattern Strategy) :
  // le service ne connaît pas l'algorithme, on peut le changer ou le mocker en test.
  private PullResult performPull(UserProfile userp, Banner banner) {
    Character character = drawStrategy.drawCharacter(banner);
    boolean isNew = updateInventory(userp, character);
    return new PullResult(character, isNew);
  }

  // Q11 : ajoute le personnage tiré à l'inventaire du joueur.
  // - Déjà possédé -> quantity + 1 (une seule ligne par couple joueur/personnage, cf. API).
  // - Pas encore possédé -> nouvelle ligne avec quantity = 1.
  // Retourne true si le personnage est nouveau (champ isNew de la réponse).
  private boolean updateInventory(UserProfile userp, Character character) {
    Optional<InventoryItem> existing =
        inventoryRepository.findByUserProfileAndCharacter(userp, character);

    InventoryItem item = existing.orElseGet(() -> InventoryItem.builder()
        .userProfile(userp)
        .character(character)
        .quantity(0)
        .build());

    item.setQuantity(item.getQuantity() + 1);
    inventoryRepository.save(item);

    return existing.isEmpty();
  }

  // Q12 : une ligne d'historique par personnage tiré (10 tirages = 10 lignes).
  private void saveHistory(UserProfile userp, Banner banner, Character character, OffsetDateTime pulledAt) {
    pullHistoryRepository.save(PullHistory.builder()
        .userProfile(userp)
        .banner(banner)
        .character(character)
        .pulledAt(pulledAt)
        .build());
  }
}
