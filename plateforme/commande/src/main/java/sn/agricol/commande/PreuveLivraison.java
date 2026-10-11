package sn.agricol.commande;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sn.agricol.commande.domaine.ControlePreuves;

@Entity
@Table(name = "preuve_livraison")
public class PreuveLivraison {

    @Id
    private UUID id;

    @Column(name = "commande_id", nullable = false)
    private UUID commandeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypePreuve nature;

    @Column(name = "cle_stockage", nullable = false, unique = true)
    private String cleStockage;

    @Column(name = "type_mime", nullable = false)
    private String typeMime;

    @Column(name = "taille_octets", nullable = false)
    private long tailleOctets;

    @Column(name = "empreinte_sha256", nullable = false)
    private String empreinteSha256;

    private String libelle;

    @Column(name = "deposee_le", nullable = false)
    private Instant deposeeLe;

    @Column(name = "deposee_par", nullable = false)
    private UUID deposeePar;

    protected PreuveLivraison() {}

    public PreuveLivraison(UUID id, UUID commandeId, TypePreuve nature, String cleStockage,
                           byte[] contenu, String libelle, UUID deposeePar) {
        this.id = id;
        this.commandeId = commandeId;
        this.nature = nature;
        this.cleStockage = cleStockage;
        this.typeMime = ControlePreuves.typeMime(contenu);
        this.tailleOctets = contenu.length;
        this.empreinteSha256 = ControlePreuves.empreinte(contenu);
        this.libelle = libelle;
        this.deposeeLe = Instant.now();
        this.deposeePar = deposeePar;
    }

    public UUID id() { return id; }
    public UUID commandeId() { return commandeId; }
    public TypePreuve nature() { return nature; }
    public String cle() { return cleStockage; }
    public String typeMime() { return typeMime; }
    public long tailleOctets() { return tailleOctets; }
    public String empreinte() { return empreinteSha256; }
    public String libelle() { return libelle; }
    public Instant deposeeLe() { return deposeeLe; }
    public UUID deposeePar() { return deposeePar; }
}
