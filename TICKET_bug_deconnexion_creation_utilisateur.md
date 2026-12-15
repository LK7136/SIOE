## Titre
Bug - Déconnexion lors de la création d'un nouvel utilisateur

## Contexte
Dans le back-office, un admin / organisateur crée un compte via **Utilisateurs → Nouvel utilisateur** (`/register`).

**Comportement actuel :**  
après validation du formulaire, l’utilisateur connecté est renvoyé vers la page **login** (`/login?success=created`).  
Ça donne l’impression d’être **déconnecté**, alors qu’il vient juste de créer un compte.

**Cause probable :**  
dans `UtilisateurController.register()`, le succès fait un :
```java
return "redirect:/login?success=created";
```
Donc ce n’est pas forcément une vraie invalidation de session : le flux renvoie volontairement vers login.

**Comportement attendu :**  
rester connecté et revenir sur la **liste des utilisateurs** (ou rester sur le back-office) avec un message de succès.

## À faire
- Après création réussie, rediriger vers `/festival/utilisateurs/liste` (et non `/login`)
- Afficher un message flash de succès (ex. « Compte créé »)
- Ne pas invalider / expirer la session de l’admin connecté
- Vérifier qu’aucun filtre sécurité / session registry ne déconnecte par erreur pendant la création
- Garder les messages d’erreur sur le formulaire si la création échoue

## Critères d’acceptation
- [ ] Admin connecté crée un utilisateur → **reste connecté**
- [ ] Redirection vers la liste des utilisateurs (pas la page login)
- [ ] Message de succès visible
- [ ] Le nouvel utilisateur apparaît bien dans la liste
- [ ] En cas d’erreur (rôle invalide, etc.), on reste sur le formulaire avec le message d’erreur

## Fichiers concernés
- `UtilisateurController.java` (`POST /register`)
- éventuellement `register.html` / `utilisateur/list.html` (message flash)
- vérifier `SecurityConfig.java` / filtres session si besoin
