package fr.episen.gacha.Entities;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * PullHistory
 */
// Q8 : entités liées à un tirage : UserProfile (qui), Banner (où),
// Character (quoi) + l'heure (quand, simple attribut, pas une entité).
// Q9 : une ligne = UN personnage tiré (un 10-pull crée 10 lignes).
@Entity
@Table(name = "pull_history")
@NoArgsConstructor // Q9 : obligatoire pour JPA (instanciation par réflexion)
@AllArgsConstructor
@Builder
@Getter
@Setter
// Q9 : @Getter/@Setter plutôt que @Data : @Data génère equals/hashCode/toString
// qui parcourent les relations LAZY (requêtes en trop, voire boucles).
public class PullHistory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  // Q9 : heure exacte du tirage (fournie par la Clock du service).
  // Nom "pulledAt" = celui de l'API et du tri de /players/me/history.
  @Column(nullable = false, updatable = false)
  private OffsetDateTime pulledAt;

  // Q9 : plusieurs tirages pour un même joueur -> @ManyToOne.
  // LAZY : on ne charge le joueur que si on en a besoin.
  // Nom "userProfile" requis par PullHistoryRepository.findByUserProfileId.
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_profile_id", nullable = false, updatable = false)
  private UserProfile userProfile;

  // Q9 : plusieurs tirages sur une même bannière -> @ManyToOne.
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "banner_id", nullable = false, updatable = false)
  private Banner banner;

  // Q9 : un même personnage peut être tiré plusieurs fois -> @ManyToOne.
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "character_id", nullable = false, updatable = false)
  private Character character;
}
