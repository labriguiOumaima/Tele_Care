package com.telecare.utilisateurs.repository;

import com.telecare.utilisateurs.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    java.util.List<Utilisateur> findByRoleIgnoreCaseAndActifTrueOrderById(String role);

    // Verification et "debit" en une seule requete : 1 = reserve, 0 = indisponible
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("UPDATE Utilisateur u SET u.disponible = false "
            + "WHERE u.id = :id AND u.actif = true AND UPPER(u.role) = 'ASSISTANT' "
            + "AND (u.disponible IS NULL OR u.disponible = true)")
    int reserver(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("UPDATE Utilisateur u SET u.disponible = true WHERE u.id = :id")
    int liberer(@org.springframework.data.repository.query.Param("id") Long id);
}
