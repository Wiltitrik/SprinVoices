# SprinVoices — Documentation utilisateur

## Accès à l’application

- **Adresse**: par défaut `http://localhost:8080`
- **Page de connexion**: `http://localhost:8080/login`

### Connexion

1. Ouvrir la page `login`.
2. Saisir **username** et **password**.
3. Valider.

Après connexion, l’application redirige automatiquement vers:
- **ADMIN** → gestion (clients/produits/factures)
- **CLIENT** → tableau de bord client

## Rôles et droits

### ADMIN

Un compte **ADMIN** peut:
- gérer les **clients**
- gérer les **produits**
- créer et administrer les **factures**

### CLIENT

Un compte **CLIENT** peut:
- consulter son **tableau de bord**
- consulter la **liste de ses factures**
- ouvrir le **détail** d’une facture
- **télécharger sa facture** au format PDF

## Navigation (pages principales)

### Espace client

- **Tableau de bord**: `GET /client`
  - affiche le total, le montant à payer, le montant payé
  - liste “Mes factures” avec un lien **Voir**
- **Factures**: `GET /invoices`
  - liste les factures du client (lecture seule)

### Espace administration

- **Clients**: `GET /customers`
  - liste des clients
  - création/modification/suppression
- **Produits**: `GET /products`
  - liste des produits
  - création/modification/suppression
- **Factures**: `GET /invoices`
  - liste de toutes les factures
  - création d’une facture pour un client
  - accès au détail d’une facture

## Gestion des factures

### Consulter une facture

- **Liste des factures**: `GET /invoices`
- **Détail**: `GET /invoices/{id}`

Selon le rôle:
- **ADMIN**: peut modifier la facture (ajout produit, facturer, payer)
- **CLIENT**: accès en lecture seule à ses propres factures

### Télécharger une facture (PDF)

Depuis le détail d’une facture, cliquer sur:
- **Télécharger (PDF)**

Ou directement via l’URL:
- `GET /invoices/{id}/download`

Le navigateur télécharge un fichier nommé:
- `facture-{id}.pdf`

## Statuts de facture

Une facture suit ces statuts:
- **CREATED**: brouillon (modifiable par ADMIN, ajout de produits possible)
- **INVOICED**: émise (paiement possible par ADMIN)
- **PAID**: payée

## Problèmes fréquents (dépannage)

### “Accès refusé” / redirection vers `/login`

- Vous n’êtes pas connecté, ou vous n’avez pas le bon rôle.
- Vérifier que le compte est bien **ADMIN** pour accéder à `/customers` et `/products`.
- Vérifier que le compte est bien **CLIENT** pour accéder à `/client`.

### “Facture introuvable” (404)

- L’ID n’existe pas, ou
- le client essaie d’accéder à la facture d’un autre client (protection volontaire).

### L’application ne démarre pas (base Oracle)

L’application utilise Oracle (voir `src/main/resources/application.properties`):
- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`

Vérifier que la base est démarrée et que les identifiants sont corrects.

