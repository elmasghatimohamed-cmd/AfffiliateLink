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
- Table `profile` : ajout de `password_hash VARCHAR(100) NOT NULL` et `role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','ADVERTISER','PUBLISHER'))`.
- Enum `Role` (ADMIN, ADVERTISER, PUBLISHER) placée dans `common`, partagée par `profil` et `security`.
- Nouvelle entité `Admin extends Profile`, table `admin (id BIGINT PK, FK → profile.id ON DELETE CASCADE)`, sur le même modèle que `publisher` et `advertiser`. `Profile` reste abstraite.
- Le rôle est fixé dans le constructeur de chaque sous-type (`Publisher`, `Advertiser`, `Admin`), sans setter : une incohérence type / rôle est impossible depuis le code.
- Le statut reste géré par `profil` (cycle de vie et événement inchangés). L'administrateur ne peut pas être suspendu (`changeStatus` refuse si `role == ADMIN`).
- `security` lit les identifiants via `profil.api` (ex. `ProfileApi.findCredentials(email)` renvoyant un record `id, email, passwordHash, role, status`) et n'accède jamais aux entités. Dépendances de `security` : `common`, `profil::api`, `profil::events`.
- Le compte administrateur initial est créé par un `ApplicationRunner` à partir de variables d'environnement (`ADMIN_EMAIL`, `ADMIN_PASSWORD`), mot de passe haché, inséré seulement s'il n'existe pas (AFS-25). Aucun secret ni hash dans Git.

**Conséquences** : migration Flyway V6 ; les profils existants n'ont pas de mot de passe → base de développement à réinitialiser (ou migration en deux temps).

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
- Contenu de l'access token : `sub` (id du profil), `role`, `type=access`, `iat`, `exp` (+15 min).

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
- Rotation atomique : `UPDATE … SET revoked_at = now() WHERE token_hash = ? AND revoked_at IS NULL AND expires_at > now()` ; 0 ligne → 401, 1 ligne → nouveau token (+7 jours) dans la même famille.
- `family_id` prépare la détection de réutilisation (AFS-32, optionnelle) sans changer le schéma.
- Suspension : `security` écoute `ProfileSuspended` et révoque les refresh tokens du profil (AFS-57).

---

## Décision n°5 — Où appliquer l'autorisation

**Statut** : validée le 01/12/2026

**Options étudiées**
- Règles de rôle par annotations (`@PreAuthorize`) sur les méthodes — écartée : règles dispersées, deux endroits à consulter.
- **Rôles centralisés au niveau URL + propriété dans les services** — retenue.

**Décision**
- Rôles : matrice rôle × route centralisée dans la `SecurityFilterChain` (`authorizeHttpRequests`), testée par AFS-48 / AFS-49.
- Propriété : vérifiée dans les services de `offer` à partir du `sub` du token ; en cas de violation, `AccessDeniedException` → 403. Tout `advertiserId` fourni par le client pour désigner un propriétaire est ignoré (un `advertiserId` reste admis comme simple filtre de recherche sur `GET /api/offers`).
- Refus par défaut : `anyRequest().denyAll()`.

**Matrice**

| Route | Accès |
|---|---|
| `POST /api/auth/register`, `/login`, `/refresh` | public |
| `POST /api/auth/logout` | authentifié |
| `/api/admin/**` | ADMIN |
| `POST /api/offers`, `PUT /api/offers/{id}` | ADVERTISER (+ propriété) |
| `GET /api/offers`, `GET /api/offers/{id}` | ADVERTISER, PUBLISHER |
| `POST /api/offers/{id}/campaigns`, `PATCH /api/campaigns/{id}/status` | ADVERTISER (+ propriété) |
| `GET /api/campaigns` | ADVERTISER, PUBLISHER (visibilité filtrée par rôle) |
| `GET /api/publishers/**`, `GET /api/advertisers/**` | authentifié (détail : US-09) |
| `POST /api/publishers`, `POST /api/advertisers` | supprimées, remplacées par `POST /api/auth/register` |
| toute autre route | refusée |

**Conséquences**
- Correction de la route `/api/offres/{id}/campaigns` en `/api/offers/{id}/campaigns` pour aligner la matrice.
- Les tests d'intégration existants des `POST` d'inscription seront remplacés par ceux de US-01.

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
