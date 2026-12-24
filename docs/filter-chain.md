# Chaîne de filtres Spring Security : trajet d'une requête

Ce document décrit le chemin d'une requête HTTP dans AffiliateLink, de son arrivée
jusqu'au contrôleur, ou jusqu'au refus (401 ou 403).

> **Vérifier l'ordre réel** : démarrer l'application avec
> `logging.level.org.springframework.security=DEBUG`. Au démarrage, Spring affiche la ligne
> `Will secure any request with [...]`, qui liste les filtres dans leur ordre exact.

## 1. Vue d'ensemble

```mermaid
flowchart TD
    A[Requête HTTP] --> B[Tomcat]
    B --> C[DelegatingFilterProxy<br/>pont Servlet → Spring]
    C --> D[FilterChainProxy<br/>choisit la SecurityFilterChain]
    D --> E[SecurityContextHolderFilter<br/>contexte vide : API stateless]
    E --> F[HeaderWriterFilter]
    F --> G{{BearerTokenAuthenticationFilter<br/>filtre JWT}}
    G -- "pas d'en-tête Bearer" --> I[AnonymousAuthenticationFilter<br/>utilisateur anonyme]
    G -- "token invalide, altéré ou expiré" --> X401a[RestAuthenticationEntryPoint<br/>401 Invalid access token / Access token expired]
    G -- "token valide" --> H[JwtDecoder : signature HS256, exp, type=access<br/>JwtAuthenticationConverter : role → ROLE_*<br/>Authentication placée dans le SecurityContext]
    H --> I
    I --> J[ExceptionTranslationFilter<br/>intercepte les refus qui suivent]
    J --> K{{AuthorizationFilter<br/>matrice des rôles}}
    K -- "route publique ou rôle autorisé" --> L[DispatcherServlet]
    K -- "refus + utilisateur anonyme" --> X401b[RestAuthenticationEntryPoint<br/>401 Authentication required]
    K -- "refus + utilisateur authentifié" --> X403a[RestAccessDeniedHandler<br/>403 Access denied]
    L --> M[Contrôleur<br/>CurrentUser.id = sub du token]
    M --> N{{Service<br/>contrôle de propriété}}
    N -- "propriétaire" --> OK[2xx]
    N -- "pas le propriétaire" --> X403b[GlobalExceptionHandler<br/>403 Access denied]
```

Le **filtre JWT** est le `BearerTokenAuthenticationFilter`, fourni par Spring Security
(`oauth2ResourceServer().jwt()` dans `SecurityConfig`). Aucun filtre maison n'est écrit.

Toutes les erreurs ont le même format JSON que le reste de l'API (`ApiResponse` : `timestamp`,
`status`, `error`, `message`, `path`).

## 2. Requête autorisée

Exemple : un advertiser crée une offre avec `POST /api/offers` et `Authorization: Bearer <token>`.

```mermaid
sequenceDiagram
    participant C as Client
    participant B as BearerTokenAuthenticationFilter
    participant D as JwtDecoder
    participant Z as AuthorizationFilter
    participant O as OfferController
    participant S as OfferService
    C->>B: POST /api/offers + Bearer token
    B->>D: décoder et valider le token
    D-->>B: Jwt valide (HS256, non expiré, type=access)
    B->>B: role ADVERTISER → ROLE_ADVERTISER, SecurityContext rempli
    B->>Z: suite de la chaîne
    Z->>Z: POST /api/offers exige ROLE_ADVERTISER : OK
    Z->>O: DispatcherServlet → contrôleur
    O->>S: createOffer(id du token, requête)
    S-->>O: offre créée pour l'advertiser du token
    O-->>C: 201 Created
```

## 3. Refus 401 : l'appelant n'est pas authentifié

Deux cas, deux composants différents, mais toujours **`RestAuthenticationEntryPoint`**
avec l'en-tête `WWW-Authenticate: Bearer` :

| Cas | Où la requête s'arrête | Message |
|---|---|---|
| Token altéré, signé avec une autre clé, `alg: none`, refresh token envoyé à la place | `BearerTokenAuthenticationFilter` (le `JwtDecoder` refuse) | `Invalid access token` |
| Token expiré | `BearerTokenAuthenticationFilter` | `Access token expired` |
| Aucun token sur une route protégée | `AuthorizationFilter` refuse un utilisateur anonyme, `ExceptionTranslationFilter` appelle l'entry point | `Authentication required` |

Dans les deux cas, **le contrôleur n'est jamais atteint**.

## 4. Refus 403 : l'appelant est authentifié mais n'a pas le droit

| Cas | Où la requête s'arrête | Composant |
|---|---|---|
| Mauvais rôle (ex. publisher sur `POST /api/offers`, advertiser sur `PATCH /api/admin/...`) | `AuthorizationFilter` | `ExceptionTranslationFilter` → `RestAccessDeniedHandler` |
| Route non listée dans la matrice (refus par défaut) | `AuthorizationFilter` (`anyRequest().denyAll()`) | `RestAccessDeniedHandler` |
| Ressource d'un autre advertiser (offre ou campagne) | Service, après le contrôleur | `ResourceOwnershipException` → `GlobalExceptionHandler` |
| Compte non actif au login ou au refresh | `AuthService` | `AccountNotActiveException` → `GlobalExceptionHandler` |

## 5. 401 ou 403 : la règle

- **401** : « je ne sais pas qui tu es » : pas de token, ou un token que je ne peux pas croire.
- **403** : « je sais qui tu es, mais tu n'as pas le droit » : mauvais rôle, pas propriétaire,
  ou compte non actif.

## 6. Routes publiques

`POST /api/advertisers`, `POST /api/publishers`, `POST /api/auth/login`, `POST /api/auth/refresh`,
`POST /api/auth/logout` sont en `permitAll()`. Elles passent la chaîne sans token. Le dispatch
d'erreur interne (`DispatcherType.ERROR`) est aussi autorisé, pour qu'une erreur 400 d'une route
publique ne soit pas transformée en 401.
