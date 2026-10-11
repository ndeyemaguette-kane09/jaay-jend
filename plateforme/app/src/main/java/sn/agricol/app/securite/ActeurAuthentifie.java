package sn.agricol.app.securite;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;

public class ActeurAuthentifie implements UserDetails {

    private final UUID id;
    private final String identifiant;
    private final String empreinte;
    private final Role role;
    private final String nom;
    private final boolean actif;
    private final boolean bloque;

    public ActeurAuthentifie(Acteur acteur) {
        this(acteur, false);
    }

    public ActeurAuthentifie(Acteur acteur, boolean bloque) {
        this.id = acteur.id();
        this.identifiant = acteur.telephone().format();
        this.empreinte = acteur.motDePasse();
        this.role = acteur.role();
        this.nom = acteur.nom();
        this.actif = acteur.estActif();
        this.bloque = bloque;
    }

    public UUID id() { return id; }
    public Role role() { return role; }
    public String nom() { return nom; }
    public boolean estAdmin() { return role == Role.ADMIN; }

    public String getNom() { return nom; }

    public String getRoleLibelle() { return role.libelle(); }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override public String getPassword() { return empreinte; }
    @Override public String getUsername() { return identifiant; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return !bloque; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return actif; }
}
