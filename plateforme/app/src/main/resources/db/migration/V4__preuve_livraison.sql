create table preuve_livraison (
    id               uuid primary key,
    commande_id      uuid         not null references commande (id),
    nature           varchar(16)  not null,
    cle_stockage     varchar(120) not null unique,
    type_mime        varchar(32)  not null,
    taille_octets    bigint       not null check (taille_octets > 0),
    empreinte_sha256 varchar(64)  not null,
    libelle          varchar(120),
    deposee_le       timestamp with time zone not null,
    deposee_par      uuid         not null references acteur (id)
);

create index idx_preuve_commande on preuve_livraison (commande_id);
