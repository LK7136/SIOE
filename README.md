# SIOE — Système d'Information pour l'Organisation d'Événements

## Objectif

**SIOE** (anciennement *HellMetz Festival*) est le fil rouge pluri-technologique du BTS SIO SLAM. Il permet d’aborder progressivement toutes les compétences de la formation, de l’intégration web jusqu’à l’architecture logicielle avancée avec API, mobile et intelligence artificielle. Vous allez concevoir et développer la plateforme officielle de gestion d’un grand festival : gestion des groupes, des concerts, de la logistique et des ressources humaines, communication avec les festivaliers, et assistant IA. Le projet est découpé en quatre grandes phases, qui couvrent toute la formation.

> **Note sur le nommage (SIOE / HellMetz) :** Le projet porte officiellement le nom **SIOE** (*Système d'Information pour l'Organisation d'Événements*) et le nom affiché dans l'interface est paramétrable dans l'application. Pour éviter de casser les imports et tests existants, les packages Java historiques (`com.hellmetz.festival`) et la classe principale `HellMetzApplication` sont conservés dans le code source.

## Table des matières

- [Versions](#versions)
- [Résumé pédagogique](#resume-pedagogique)
- [Structure du projet](#structure-du-projet)
- [Travail demandé](#travail-demande)
  - [Étape 1 — Frontoffice](#etape-1)
  - [Étape 2 — Backoffice](#etape-2)
  - [Compléter le CRUD](#crud)
- [Connexion à la base de données](#connexion-base)
- [Prérequis](#prerequis)
- [Lancer l’application](#lancer)
- [Bonus](#bonus)
- [Règles Git](#regles-git)
- [Sécurité et keystore](#securite-keystore)
- [Besoin d’aide](#aide)

<a id="versions"></a>

## Versions

Tableau à compléter au fil du projet. Indiquez la version, la date et ce que la mise à jour apporte.

<table>
<thead>
<tr>
<th>Version</th>
<th>Date</th>
<th>Changements</th>
</tr>
</thead>
<tbody>
<tr>
<td>v2.4.6</td>
<td>02/12/2026</td>
<td>
<ul>
<li>Déconnexion immédiate d’un utilisateur lors de la modification de son rôle (et renforcement sécurité sessions / admin unique) (<a href="https://github.com/LK7136/SIOE/pull/170">PR #170</a>)</li>
<li>Correction du positionnement de « Mon profil » dans la sidebar (sans scroll indésirable) (<a href="https://github.com/LK7136/SIOE/pull/174">PR #174</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.4.5</td>
<td>01/12/2026</td>
<td>
<ul>
<li>Homogénéisation des boutons du back-office (<a href="https://github.com/LK7136/SIOE/issues/146">#146</a>, <a href="https://github.com/LK7136/SIOE/pull/149">PR #149</a>)</li>
<li>Détection des conflits de programmation sur une même scène (<a href="https://github.com/LK7136/SIOE/issues/13">#13</a>, <a href="https://github.com/LK7136/SIOE/pull/147">PR #147</a>)</li>
<li>Planning : onglet Alertes (création, détail, validation, droits) + retrait du KPI Balances (<a href="https://github.com/LK7136/SIOE/issues/151">#151</a>, <a href="https://github.com/LK7136/SIOE/pull/155">PR #155</a>)</li>
<li>Noms et emojis du menu modifiables dans les paramètres (<a href="https://github.com/LK7136/SIOE/pull/154">PR #154</a>)</li>
<li>Automatisation des horaires de balance depuis les paramètres de programmation (<a href="https://github.com/LK7136/SIOE/issues/70">#70</a>, <a href="https://github.com/LK7136/SIOE/pull/156">PR #156</a>)</li>
<li>Scène obligatoire à la création / édition d’un concert (<a href="https://github.com/LK7136/SIOE/issues/152">#152</a>, <a href="https://github.com/LK7136/SIOE/pull/158">PR #158</a>)</li>
<li>Accès au plan de scène réservé aux rôles ADMIN et ORGANISATEUR (<a href="https://github.com/LK7136/SIOE/issues/157">#157</a>, <a href="https://github.com/LK7136/SIOE/pull/159">PR #159</a>)</li>
<li>Page « Mon profil » (<a href="https://github.com/LK7136/SIOE/pull/160">PR #160</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.4.0</td>
<td>30/11/2026</td>
<td>
<ul>
<li>Formulaire concert : statut métier, durée en direct, messages flash (<a href="https://github.com/LK7136/SIOE/issues/14">#14</a>, <a href="https://github.com/LK7136/SIOE/pull/140">PR #140</a>)</li>
<li>Ajout des tests automatisés (<a href="https://github.com/LK7136/SIOE/issues/32">#32</a>, <a href="https://github.com/LK7136/SIOE/pull/141">PR #141</a>)</li>
<li>Nouvelle rubrique Planning : timeline par scène + popup de détail (<a href="https://github.com/LK7136/SIOE/issues/138">#138</a>, <a href="https://github.com/LK7136/SIOE/pull/143">PR #143</a>)</li>
<li>Photos artistes / groupes stockées en base et visibles pour tous (<a href="https://github.com/LK7136/SIOE/issues/144">#144</a>, <a href="https://github.com/LK7136/SIOE/pull/145">PR #145</a>)</li>
<li>Photo de profil utilisateur à la création / édition (<a href="https://github.com/LK7136/SIOE/pull/135">PR #135</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.3.1</td>
<td>26/11/2026</td>
<td>
<ul>
<li>Préférences d’affichage propres à chaque utilisateur (<a href="https://github.com/LK7136/SIOE/issues/107">#107</a>, <a href="https://github.com/LK7136/SIOE/pull/128">PR #128</a>)</li>
<li>Dashboard : liste « Mes widgets » au thème du site + au moins un widget obligatoire (<a href="https://github.com/LK7136/SIOE/issues/106">#106</a>, <a href="https://github.com/LK7136/SIOE/pull/125">PR #125</a>)</li>
<li>Correction erreur 404 / aperçu plan technique des scènes (<a href="https://github.com/LK7136/SIOE/issues/113">#113</a>, <a href="https://github.com/LK7136/SIOE/pull/133">PR #133</a>)</li>
<li>Logs exclus du dépôt via <code>.gitignore</code> (<a href="https://github.com/LK7136/SIOE/issues/132">#132</a>, <a href="https://github.com/LK7136/SIOE/pull/134">PR #134</a>)</li>
<li>Champ Style obligatoire pour les artistes (<a href="https://github.com/LK7136/SIOE/issues/100">#100</a>, <a href="https://github.com/LK7136/SIOE/pull/137">PR #137</a>)</li>
<li>Endpoints AJAX du back-office déplacés sous <code>/interne</code> + validation des entrées (<a href="https://github.com/LK7136/SIOE/issues/41">#41</a>, <a href="https://github.com/LK7136/SIOE/pull/89">PR #89</a>)</li>
<li>Restauration de la page <code>GET /dashboard/parametres</code> (<a href="https://github.com/LK7136/SIOE/pull/139">PR #139</a>)</li>
<li>Correction affichage des artistes sans groupe à l’édition d’un groupe (<a href="https://github.com/LK7136/SIOE/issues/124">#124</a>, <a href="https://github.com/LK7136/SIOE/pull/130">PR #130</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.3.0</td>
<td>24/11/2026</td>
<td>
<ul>
<li>À la modification d’un utilisateur, enregistre tous les champs (nom, prénom, e-mail, identifiant, rôle, actif) ; mot de passe conservé si le champ est vide, sinon ré-encodé (<a href="https://github.com/LK7136/SIOE/issues/16">#16</a>, <a href="https://github.com/LK7136/SIOE/pull/42">PR #42</a>)</li>
<li>Photos artistes et groupes gérées via <code>StorageService</code> dans <code>uploads/artiste_image</code> et <code>uploads/groupe_image</code> (plus de chemin local fixe) (<a href="https://github.com/LK7136/SIOE/pull/118">#118</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.2.1</td>
<td>05/11/2026</td>
<td>
<ul>
<li>Sur le tableau de bord, barre de défilement des modules affichée seulement si le contenu déborde</li>
<li>Pagination des listes adaptée aux couleurs de la charte du site</li>
<li>Correction de l’affichage et de la sauvegarde du logo (logo par défaut si aucun n’est en base)</li>
<li>Refonte des pages de création et d’édition des utilisateurs (<code>utilisateur/edit.html</code>)</li>
<li>Ajout de <code>editUtilisateurStyle.css</code> au layout et mise à jour du menu associé</li>
</ul>
</td>
</tr>
<tr>
<td>v2.2.0</td>
<td>04/11/2026</td>
<td>
<ul>
<li>Surbrillance de l’onglet actif (ActiveMenu) pour Scènes, Artistes et Utilisateurs dans la sidebar (<a href="https://github.com/LK7136/SIOE/issues/73">#73</a>)</li>
<li>Upload et personnalisation du logo dans Paramètres (sidebar + favicon) (<a href="https://github.com/LK7136/SIOE/issues/71">#71</a>)</li>
<li>Nom de l’application lu depuis les paramètres et affiché dans le titre navigateur, la sidebar et l’en-tête (<a href="https://github.com/LK7136/SIOE/issues/65">#65</a>)</li>
<li>Aperçu du plan technique réparé dans l’édition des scènes (URL fichier correcte, plus d’image cassée) (<a href="https://github.com/LK7136/SIOE/issues/67">#67</a>)</li>
<li>Dates de concert limitées à la fenêtre du festival, avec contrôles HTML et serveur (<a href="https://github.com/LK7136/SIOE/issues/12">#12</a>)</li>
<li>Persistance du logo applicatif en base et affichage cohérent dans les vues</li>
</ul>
</td>
</tr>
<tr>
<td>v2.1.0</td>
<td>13/10/2026</td>
<td>
<ul>
<li>Pages d’erreur HTTP 403, 405 et 500 stylées sur le modèle de la 404 (<a href="https://github.com/LK7136/SIOE/issues/20">#20</a>)</li>
<li>Nettoyage sécurité du dépôt : secrets, <code>.gitignore</code>, keystore SSL retiré du dépôt et documenté pour génération locale (<a href="https://github.com/LK7136/SIOE/issues/31">#31</a>)</li>
<li>Formulaire utilisateurs : grille des permissions affichée et pré-cochée selon le rôle (<a href="https://github.com/LK7136/SIOE/issues/15">#15</a>)</li>
<li>Enregistrement des paramètres fiabilisé : validation par type, messages flash, plus de décalage des valeurs (<a href="https://github.com/LK7136/SIOE/issues/10">#10</a>)</li>
<li>Onglets Paramètres et Utilisateurs remontés en haut de la sidebar (<a href="https://github.com/LK7136/SIOE/issues/59">#59</a>)</li>
<li>Page Paramètres : ajustements d’affichage et centrage du champ « Nom de l’application »</li>
<li>Journalisation Logback (<code>logback-spring.xml</code>) : console en dev, fichiers <code>logs/sioe.log</code> / audit en prod avec rotation et exclusion du dépôt via <code>.gitignore</code> (<a href="https://github.com/LK7136/SIOE/issues/23">#23</a>)</li>
</ul>
</td>
</tr>
<tr>
<td>v2.01</td>
<td>06/10/2026</td>
<td>
<ul>
<li>Correction du nommage des scripts SQL dans <code>db/migration</code> et alignement avec l’entité <code>Edition</code></li>
</ul>
</td>
</tr>
<tr>
<td>v2.0</td>
<td>18/09/2026</td>
<td>
<ul>
<li>Initialisation de l’application avec le framework Spring Boot</li>
</ul>
</td>
</tr>
</tbody>
</table>

## Partie technique

<a id="resume-pedagogique"></a>

### Résumé pédagogique (version courte)

| Phase | Livrable | Compétences clés |
|-------|----------|------------------|
| 1 | Site statique | HTML/CSS/JS, Docker, Git |
| 2 | Backoffice organisateurs | Spring Boot, Spring MVC, PostgreSQL, Spring Security |
| 3 | API REST + App mobile | REST, Swagger, Flutter, JSON |
| 4 | Assistant IA + Optimisation | IA, Redis, DevOps |

<a id="structure-du-projet"></a>

### Structure du projet

```text
src/
└── main/
    ├── java/
    │   └── com/hellmetz/festival/        → Package historique conservé (projet SIOE)
    │       ├── concert/
    │       ├── config/
    │       ├── controller/
    │       ├── dashboard/
    │       ├── model/
    │       ├── parametre/
    │       ├── planning/
    │       ├── repository/
    │       ├── security/
    │       ├── service/
    │       └── HellMetzApplication.java
    └── resources/
        ├── assets/
        ├── db/
        │   └── migration/               → Scripts SQL et migrations
        ├── static/                      → Fichiers statiques (CSS, JS, images, plans…)
        ├── templates/                   → Vues Thymeleaf
        ├── application.properties
        ├── application.properties.example
        └── logback-spring.xml