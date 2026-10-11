create table proposition (
    id            uuid primary key,
    code          varchar(8)    not null unique,
    besoin_id     uuid          not null references besoin (id),
    offre_id      uuid          not null references offre (id),
    acheteur_id   uuid          not null references acteur (id),
    producteur_id uuid          not null references acteur (id),
    quantite_kg   numeric(12,3) not null check (quantite_kg > 0),
    prix_par_kg   numeric(12,2) not null check (prix_par_kg >= 0),
    statut        varchar(16)   not null,
    envoyee_le    timestamp with time zone   not null,
    repondue_le   timestamp with time zone
);

create index idx_proposition_producteur on proposition (producteur_id, statut);
create index idx_proposition_besoin on proposition (besoin_id);

create table commande (
    id                     uuid primary key,
    reference              varchar(8)    not null unique,
    besoin_id              uuid          not null references besoin (id),
    offre_id               uuid          not null references offre (id),
    acheteur_id            uuid          not null references acteur (id),
    producteur_id          uuid          not null references acteur (id),
    quantite_kg            numeric(12,3) not null check (quantite_kg > 0),
    prix_par_kg            numeric(12,2) not null check (prix_par_kg >= 0),
    montant_initial        numeric(14,2) not null,
    statut                 varchar(32)   not null,
    confirmee_le           timestamp with time zone   not null,
    transport_affecte_le   timestamp with time zone,
    livree_le              timestamp with time zone,
    constatee_le           timestamp with time zone,
    fin_delai_contestation timestamp with time zone,
    poids_conforme_kg      numeric(12,3),
    poids_rebute_kg        numeric(12,3),
    montant_du             numeric(14,2),
    taux_conformite        numeric(6,4),
    motif_contestation     varchar(500),
    motif_arbitrage        varchar(500),
    arbitree_le            timestamp with time zone,
    motif_annulation       varchar(500),
    soldee_le              timestamp with time zone
);

create index idx_commande_a_solder on commande (statut, fin_delai_contestation);
create index idx_commande_producteur on commande (producteur_id);
