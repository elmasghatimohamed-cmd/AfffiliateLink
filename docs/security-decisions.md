# Décisions d'architecture — Sécurité AffiliateLink

Sprint sécurité (AFS) — ticket AFS-20. Chaque décision suit la méthode : concepts → analyse → options → validation → documentation.

---

## Décision n°1 — Un module Spring Modulith dédié `security`

**Statut** : validée le 30/11/2026 (confirmée par le formateur)

**Décision** : toute la sécurité (authentification, tokens, configuration Spring Security) vit dans un nouveau module applicatif `ma.affilatelink.security`, à côté de `common`, `profil` et `offer`.

**Conséquences** : les règles de sécurité restent isolées du métier ; les dépendances du module sont déclarées dans son `package-info.java` et vérifiées par `ModularityTest`.

---

## Décision n°2 — Modèle d'identité

**Statut** : validée le 01/12/2026

**Contexte** : `Profile` (abstraite, héritage JOINED vers `Publisher` et `Advertiser`) porte déjà `email` (unique) et `status` (PENDING / ACTIVE / SUSPENDED) avec `activate()` / `suspend()` et l'événement `ProfileSuspended`. Il n'existait ni mot de passe, ni rôle, ni administrateur.

**Options étudiées**
- Table `user_account` séparée dans `security` avec identifiant partagé — écartée : duplication de l'email et du statut, refonte importante du module `profil`.
- Table `roles` + `role_id` — écartée : deux listes (enum + table) à synchroniser pour 3 rôles fixes et un seul rôle par utilisateur.
- Retirer `abstract` de `Profile` pour charger l'admin — écartée : casse l'encapsulation du modèle.
- **Identifiants dans `profile` + colonne `role` contrainte + entité `Admin`** — retenue.

**Décision**
- Table `profile` : ajout de `password_hash VARCHAR(100) NOT NULL`, `role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','ADVERTISER','PUBLISHER'))` et `token_version INTEGER NOT NULL DEFAULT 0` (voir décision n°7).
- Enum `Role` (ADMIN, ADVERTISER, PUBLISHER) placée dans `profil.api` (révisé le 02/12/2026) : le rôle est un concept d'identité, porté par le module `profil` et lisible par `security` via l'API publique de `profil`.
- Nouvelle entité `Admin extends Profile`, table `admin (id BIGINT PK, FK → profile.id ON DELETE CASCADE)`, sur le même modèle que `publisher` et `advertiser`. `Profile` reste abstraite.
- Le rôle est fixé dans le constructeur de chaque sous-type (`Publisher`, `Advertiser`, `Admin`), sans setter : une incohérence type / rôle est impossible depuis le code.
- Le statut reste géré par `profil` (cycle de vie et événement inchangés). L'administrateur ne peut pas être suspendu : `Admin` redéfinit `suspend()` et lève `InvalidProfileStatusException` (409), la règle est portée par le domaine (révisé le 02/12/2026).
- L'inscription reste dans le module `profil`, sur les routes existantes `POST /api/advertisers` et `POST /api/publishers` complétées d'un mot de passe (critères de US-01) ; le mot de passe est haché avec le `PasswordEncoder` fourni par Spring Security.
- `security` lit les identifiants via `profil.api` (`ProfileApi.findCredentials(email)`, recherche insensible à la casse, renvoyant le record `ProfileCredentials(id, email, passwordHash, role, active, tokenVersion)` : `security` ne connaît pas `ProfileStatus`) et n'accède jamais aux entités. Dépendances de `security` : `common`, `profil::api`, `profil::events`.
- Le compte administrateur initial est créé par `AdminAccountInitializer` (`ApplicationRunner` du module `profil`) à partir de variables d'environnement (`ADMIN_EMAIL`, `ADMIN_PASSWORD`), mot de passe haché, inséré seulement s'il n'existe pas (AFS-25). Aucun secret ni hash dans Git.

**Conséquences** : migrations Flyway V6 (colonnes de `profile`, table `admin`) et V7 (`refresh_token`). Les profils existants n'ont pas de mot de passe : **la base de développement est réinitialisée avant V6** (choix du 01/12/2026, plutôt qu'une colonne nullable) ; V6 s'interrompt avec un message explicite si la table `profile` contient des lignes.

---

## Décision n°3 — Émission et validation des JWT

**Statut** : validée le 01/12/2026

**Options étudiées**
- Filtre maison (`JwtAuthenticationFilter`) + jjwt — écartée : on réécrirait ce que Spring Security fournit.
- **`spring-boot-starter-oauth2-resource-server` (Nimbus)** — retenue.

**Décision**
- Validation : `BearerTokenAuthenticationFilter` + `JwtDecoder` (signature, algorithme, expiration gérés nativement) + validateur du claim `type = access`.
- Émission : `JwtEncoder` (Nimbus).
- Rôles : `JwtAuthenticationConverter` transformant le claim `role` en autorité `ROLE_<ROLE>`.
- Algorithme : **HS256**, clé secrète ≥ 256 bits externalisée (AFS-24). L'application émet et valide ses propres tokens : une paire de clés (RS256) n'apporte rien ici.
- Contenu de l'access token : `sub` (id du profil), `role`, `ver` (`token_version`, décision n°7), `type=access`, `iat`, `exp` (+15 min).

**Conséquences** : AFS-40 / AFS-41 deviennent de la configuration (décodeur + convertisseur) et ses tests, plus un filtre maison.

---

## Décision n°4 — Refresh token

**Statut** : validée le 01/12/2026

**Contexte** : 7 jours glissants, rotation obligatoire, renouvellement atomique, déconnexion = révocation de la session, suspension = invalidation. Ces règles imposent un état côté serveur.

**Options étudiées**
- Refresh token JWT — écartée : il faudrait de toute façon le chercher en base.
- **Token opaque haché en base** — retenue.

**Décision**
- Génération : 32 octets `SecureRandom`, encodés en Base64url, renvoyés au client.
- Stockage : uniquement le hash SHA-256 (valeur à forte entropie, recherche par égalité nécessaire ; BCrypt reste réservé aux mots de passe).
- Table `refresh_token` : `id`, `profile_id` (FK → profile.id), `token_hash` (unique), `family_id`, `expires_at`, `revoked_at`, `created_at`.
- Rotation atomique : `UPDATE … SET revoked_at = now() WHERE token_hash = ? AND revoked_at IS NULL AND expires_at > now()` ; 0 ligne → 401, 1 ligne → nouveau token (+7 jours) dans la même famille. Implémentation : `RefreshTokenRepository.consumeIfActive`, appelé par `RefreshTokenService.consume` dans la transaction de `AuthService.refresh` (consommation et émission du nouveau couple dans la même transaction). Sous PostgreSQL (READ COMMITTED), une requête concurrente attend le verrou de ligne puis met à jour 0 ligne. Vérifié par les tests unitaires de `RefreshTokenService` (0 ligne mise à jour → refus).
- `family_id` prépare la détection de réutilisation (AFS-32, optionnelle) sans changer le schéma.
- Suspension : `security` écoute `ProfileSuspended` et révoque les refresh tokens du profil (`SuspendedProfileTokenRevoker`, voir décision n°7).

---

## Décision n°5 — Où appliquer l'autorisation

**Statut** : validée le 01/12/2026

**Options étudiées**
- Règles de rôle par annotations (`@PreAuthorize`) sur les méthodes — écartée : règles dispersées, deux endroits à consulter.
- **Rôles centralisés au niveau URL + propriété dans les services** — retenue.

**Décision**
- Rôles : matrice rôle × route centralisée dans la `SecurityFilterChain` (`authorizeHttpRequests`).
- Propriété : vérifiée dans les services de `offer` à partir du `sub` du token ; en cas de violation, `ResourceOwnershipException` (module `common`) → 403 par le `GlobalExceptionHandler` (une `AccessDeniedException` levée dans un service ne passe pas par l'`ExceptionTranslationFilter`, voir décision n°6). Tout `advertiserId` fourni par le client pour désigner un propriétaire est ignoré (un `advertiserId` reste admis comme simple filtre de recherche sur `GET /api/offers`).
- Refus par défaut : `anyRequest().denyAll()`.
- Accès d'un publisher à son profil (US-09) : `GET /api/publishers/{id}` est protégé dans la `SecurityFilterChain` par un `AuthorizationManager` (`hasAnyRole("ADVERTISER", "ADMIN")` ou rôle PUBLISHER avec `{id}` égal au `sub`) ; la règle reste centralisée avec le reste de la matrice. `GET /api/publishers` reste réservé à ADVERTISER et ADMIN.
- Visibilité des campagnes (US-08) : appliquée dans `CampaignServiceImpl` par des requêtes du repository selon le rôle (advertiser : `findByOffer_AdvertiserId…` ; publisher : `findByStatus(ACTIVE)` ; admin : tout), et dans `OfferServiceImpl` pour les campagnes incluses dans une offre. Le contrôleur ne filtre rien : il transmet l'appelant (`Viewer` : `sub` et rôle du token).

**Matrice** — la référence fonctionnelle est la matrice validée de US-06 (backlog) ; elle remplace celle rédigée initialement ici.

| Route | Accès |
|---|---|
| `POST /api/advertisers`, `POST /api/publishers` (inscription) | public |
| `POST /api/auth/login`, `/refresh`, `/logout` | public (le logout présente le refresh token, sans access token) |
| `PATCH /api/admin/profiles/{id}/status` | ADMIN |
| `POST /api/offers`, `PUT /api/offers/{id}` | ADVERTISER (+ propriété) |
| `POST /api/offres/{id}/campaigns`, `PATCH /api/campaigns/{id}/status` | ADVERTISER (+ propriété) |
| `GET /api/offers`, `GET /api/offers/{id}`, `GET /api/campaigns` | tous les rôles authentifiés (visibilité des campagnes filtrée par rôle) |
| `GET /api/advertisers`, `GET /api/advertisers/{id}` | tous les rôles authentifiés |
| `GET /api/publishers`, `GET /api/publishers/{id}` | ADVERTISER, ADMIN ; PUBLISHER pour son seul profil (US-09) |
| toute autre route | refusée |

**Conséquences**
- Le préfixe `/api/offres` est conservé sans renommage (choix de US-06) ; `POST /api/offers/{id}/campaigns` n'existe pas → 403.
- Les routes publiques sont déclarées une à une avec leur méthode, sans motif générique, et le dispatch `DispatcherType.ERROR` est autorisé pour que les 400 des routes publiques ne deviennent pas des 401 (SEC-T05).

---

## Décision n°6 — Format des erreurs de sécurité

**Statut** : validée le 01/12/2026

**Contexte**
- `GlobalExceptionHandler` contient un `@ExceptionHandler(Exception.class)` : une `AccessDeniedException` levée par un service serait transformée en 500 au lieu de 403.
- Les erreurs 401 / 403 produites dans la chaîne de filtres (token absent ou invalide, rôle refusé) n'atteignent jamais les contrôleurs : par défaut, Spring répond avec un corps vide, hors du format `ApiResponse`.

**Décision**
- Fabrique commune dans `common` construisant l'`ApiResponse` (extraite de `buildError`), utilisée par les deux chemins (AFS-59).
- Dans `security` : un `AuthenticationEntryPoint` (401 + en-tête `WWW-Authenticate: Bearer`) et un `AccessDeniedHandler` (403), qui écrivent le JSON avec l'`ObjectMapper` de Spring pour un format de date identique.
- Dans `GlobalExceptionHandler` : handlers explicites `AccessDeniedException` → 403 et `AuthenticationException` → 401, placés avant le catch-all.
- Messages génériques :
  - email inconnu ou mauvais mot de passe → même 401 « Invalid email or password » (pas d'énumération de comptes) ;
  - compte PENDING ou SUSPENDED avec le bon mot de passe → 403 « Account is not active » ;
  - jamais de détail sur le token ni de stack trace.

---

## Décision n°7 — Suspension immédiate des access tokens

**Statut** : validée le 01/12/2026

**Contexte** : la suspension doit couper l'accès immédiatement (US-10), alors qu'un access token reste valide 15 minutes et n'est pas stocké côté serveur.

**Options étudiées**
- Accepter jusqu'à 15 minutes d'accès après suspension — écartée : contraire à US-10.
- Vérifier le statut du profil à chaque requête — écartée : ne refuse pas les tokens émis avant une suspension suivie d'une réactivation.
- **Compteur `token_version` sur le profil** — retenue.

**Décision**
- `profile.token_version` (entier, ne décroît jamais) est incrémenté par `Profile.suspend()`, dans la transaction de la suspension.
- L'access token porte la version courante dans le claim `ver`.
- À chaque requête, un validateur du `JwtDecoder` compare `ver` à la version courante et vérifie que le compte est ACTIVE (lecture via `ProfileApi`) ; sinon 401. Implémentation : `AccountStateValidator`, ajouté au `DelegatingOAuth2TokenValidator` de `SecurityConfig.jwtDecoder` après les validateurs par défaut et `AccessTokenTypeValidator` ; le refus part vers `RestAuthenticationEntryPoint` (401 « Invalid access token »).
- Les refresh tokens du profil sont révoqués par un écouteur de `ProfileSuspended` dans la même transaction : `SuspendedProfileTokenRevoker`, `@EventListener` synchrone (et non `@ApplicationModuleListener`, asynchrone après commit), pour qu'aucun refresh ne soit possible entre la suspension et la révocation.

**Conséquences** : tout token émis avant une suspension reste refusé, même après réactivation ; une lecture par requête authentifiée, sur la clé primaire de `profile`.
