package fr.episen.gacha;

import java.security.SecureRandom;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anySet;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.episen.gacha.Entities.Banner;
import fr.episen.gacha.Entities.Character;
import fr.episen.gacha.Entities.Element;
import fr.episen.gacha.Entities.Rates;
import fr.episen.gacha.Repository.CharacterRepository;
import fr.episen.gacha.Service.CharacterDrawStrategy;

@ExtendWith(MockitoExtension.class)
public class CharacterDrawStrategyTest {

  @Mock
  private SecureRandom randomGenerator;

  @Mock
  private CharacterRepository characterRepository;

  @InjectMocks
  private CharacterDrawStrategy drawStrategy;

  private Banner banner;

  @BeforeEach
  void setUp() {
    banner = Banner.builder()
        .id(10L)
        .name("Festival")
        .costPerPull(100)
        .enabled(true)
        .rates(
            Rates.of(
                "0.20",
                "0.20",
                "0.20",
                "0.20",
                "0.20"))
        .featuredCharacterIds(
            LongStream.rangeClosed(1, 20)
                .boxed()
                .collect(Collectors.toSet()))
        .build();

    List<Character> characters = List.of(
        Character.builder()
            .id(1L)
            .name("Kokiri")
            .element(Element.FIRE)
            .rarity(1)
            .build(),
        Character.builder()
            .id(2L)
            .name("Deku")
            .element(Element.WATER)
            .rarity(1)
            .build(),

        Character.builder()
            .id(3L)
            .name("Tingle")
            .element(Element.EARTH)
            .rarity(2)
            .build(),
        Character.builder()
            .id(4L)
            .name("Malon")
            .element(Element.WIND)
            .rarity(2)
            .build(),

        Character.builder()
            .id(5L)
            .name("Impa")
            .element(Element.FIRE)
            .rarity(3)
            .build(),
        Character.builder()
            .id(6L)
            .name("Darunia")
            .element(Element.WATER)
            .rarity(3)
            .build(),

        Character.builder()
            .id(7L)
            .name("Midna")
            .element(Element.EARTH)
            .rarity(4)
            .build(),
        Character.builder()
            .id(8L)
            .name("Sheik")
            .element(Element.WIND)
            .rarity(4)
            .build(),

        Character.builder()
            .id(9L)
            .name("Zelda")
            .element(Element.FIRE)
            .rarity(5)
            .build(),
        Character.builder()
            .id(10L)
            .name("Link")
            .element(Element.WATER)
            .rarity(5)
            .build());

    when(characterRepository.findByIdInAndRarity(anySet(), anyInt()))
        .thenAnswer(invocation -> {
          Set<Long> ids = invocation.getArgument(0);
          int rarity = invocation.getArgument(1);

          return characters.stream()
              .filter(character -> ids.contains(character.getId()))
              .filter(character -> character.getRarity() == rarity)
              .toList();
        });
  }

  // Q14 : rates = 0.2 partout -> sommes cumulées 0.2, 0.4, 0.6, 0.8, 1.0.
  // Rang N = valeurs dans ]0.2*(N-1) ; 0.2*N]. On prend le milieu : 0.2*N - 0.1
  // (loin des bornes -> pas de souci d'arrondi des double).
  @Test
  void shouldDrawNStarsWhenRandomValueIsInNStarRange() {
    // Q14 : on fixe le choix du personnage dans la rareté (le 1er de la liste).
    when(randomGenerator.nextInt(anyInt())).thenReturn(0);

    for (int n = 1; n <= 5; n++) {
      // Q14 : on contrôle le hasard grâce au mock -> test déterministe.
      when(randomGenerator.nextDouble()).thenReturn(0.2 * n - 0.1);

      Character drawn = drawStrategy.drawCharacter(banner);

      assertThat(drawn.getRarity()).isEqualTo(n);
    }
  }

  // Q15 : rareté 1 -> personnages 1 (Kokiri) et 2 (Deku).
  // On fait renvoyer à nextInt l'indice 0 puis 1 : les deux doivent sortir.
  @Test
  void shouldBeAbleToDrawEveryCharacterOfRarity() {
    when(randomGenerator.nextDouble()).thenReturn(0.1); // Q15 : toujours rareté 1
    when(randomGenerator.nextInt(2)).thenReturn(0, 1);  // Q15 : 2 persos de rareté 1

    Set<Long> drawnIds = IntStream.range(0, 2)
        .mapToObj(i -> drawStrategy.drawCharacter(banner).getId())
        .collect(Collectors.toSet());

    assertThat(drawnIds).containsExactlyInAnyOrder(1L, 2L);
  }

  // Q16 : une valeur aléatoire par tranche (milieu de chaque tranche de 0.2)
  // -> on doit obtenir les 5 raretés.
  @Test
  void shouldDrawEveryRarity() {
    when(randomGenerator.nextDouble()).thenReturn(0.1, 0.3, 0.5, 0.7, 0.9);
    when(randomGenerator.nextInt(anyInt())).thenReturn(0);

    Set<Integer> drawnRarities = IntStream.range(0, 5)
        .mapToObj(i -> drawStrategy.drawCharacter(banner).getRarity())
        .collect(Collectors.toSet());

    assertThat(drawnRarities).containsExactlyInAnyOrder(1, 2, 3, 4, 5);
  }
}
