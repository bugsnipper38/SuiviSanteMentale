CREATE DATABASE IF NOT EXISTS suivi_sante_mentale CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE suivi_sante_mentale;

-- 1. Utilisateurs
CREATE TABLE utilisateur (
id INT AUTO_INCREMENT PRIMARY KEY,
nom VARCHAR(100) NOT NULL,
email VARCHAR(254) NOT NULL,
mot_de_passe_hash VARCHAR(255) NOT NULL,
CONSTRAINT uq_utilisateur_email UNIQUE (email)
) ENGINE = InnoDB;

-- 2. Journal d'humeur
CREATE TABLE entree_humeur (
id INT AUTO_INCREMENT PRIMARY KEY,
date_saisie DATE NOT NULL,
score TINYINT NOT NULL,
commentaire TEXT,
utilisateur_id INT NOT NULL,
CONSTRAINT chk_humeur_score CHECK (score BETWEEN 1 AND 5),
CONSTRAINT uq_humeur_utilisateur_date UNIQUE (utilisateur_id, date_saisie),
CONSTRAINT fk_humeur_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- 3. Habitudes
CREATE TABLE habitude (
id INT AUTO_INCREMENT PRIMARY KEY,
nom VARCHAR(100) NOT NULL,
description TEXT,
active BOOLEAN NOT NULL DEFAULT TRUE,
utilisateur_id INT NOT NULL,
CONSTRAINT fk_habitude_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- 4. Suivi quotidien des habitudes
CREATE TABLE suivi_habitude (
id INT AUTO_INCREMENT PRIMARY KEY,
date_suivi DATE NOT NULL,
realisee BOOLEAN NOT NULL,
habitude_id INT NOT NULL,
CONSTRAINT uq_suivi_habitude_date UNIQUE (habitude_id, date_suivi),
CONSTRAINT fk_suivi_habitude FOREIGN KEY (habitude_id) REFERENCES habitude(id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- 5. Rappels quotidiens
CREATE TABLE rappel (
id INT AUTO_INCREMENT PRIMARY KEY,
titre VARCHAR(150) NOT NULL,
heure TIME NOT NULL,
actif BOOLEAN NOT NULL DEFAULT TRUE,
utilisateur_id INT NOT NULL,
CONSTRAINT fk_rappel_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- 6. Alertes recues
CREATE TABLE alerte (
id INT AUTO_INCREMENT PRIMARY KEY,
message VARCHAR(500) NOT NULL,
date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
lue BOOLEAN NOT NULL DEFAULT FALSE,
utilisateur_id INT NOT NULL,
rappel_id INT NULL,
CONSTRAINT fk_alerte_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE,
CONSTRAINT fk_alerte_rappel FOREIGN KEY (rappel_id) REFERENCES rappel(id) ON DELETE SET NULL
) ENGINE = InnoDB;
