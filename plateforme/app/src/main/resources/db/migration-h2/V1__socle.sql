create table acteur (
    id               uuid primary key,
    nom              varchar(160)  not null,
    telephone        varchar(20)   not null unique,
    role             varchar(32)   not null,
    zone             varchar(120),
    verifie          boolean       not null default false,
    indice_fiabilite integer       not null default 50,
    cree_le          timestamp with time zone   not null
);

create index idx_acteur_role on acteur (role);

create table besoin (
    id                uuid primary key,
    acheteur_id       uuid          not null references acteur (id),
    filiere           varchar(32)   not null,
    quantite_kg       numeric(12,3) not null check (quantite_kg > 0),
    qualite_minimale  varchar(2)    not null,
    prix_cible_par_kg numeric(12,2) not null check (prix_cible_par_kg >= 0),
    debut_fenetre     date          not null,
    fin_fenetre       date          not null,
    lieu_nom          varchar(160)  not null,
    lieu_latitude     double precision not null,
    lieu_longitude    double precision not null,
    rayon_maximal_km  integer       not null,
    statut            varchar(32)   not null,
    cree_le           timestamp with time zone   not null,
    constraint fenetre_coherente check (fin_fenetre >= debut_fenetre)
);

create index idx_besoin_statut_filiere on besoin (statut, filiere);

create table offre (
    id               uuid primary key,
    reference        varchar(12)   not null unique,
    producteur_id    uuid          not null references acteur (id),
    filiere          varchar(32)   not null,
    quantite_kg      numeric(12,3) not null check (quantite_kg > 0),
    qualite          varchar(2)    not null,
    prix_par_kg      numeric(12,2) not null check (prix_par_kg >= 0),
    disponible_le    date          not null,
    lieu_nom         varchar(160)  not null,
    lieu_latitude    double precision not null,
    lieu_longitude   double precision not null,
    indice_fiabilite integer       not null,
    statut           varchar(32)   not null,
    canal            varchar(16)   not null,
    cree_le          timestamp with time zone   not null
);

create index idx_offre_statut_filiere on offre (statut, filiere);

create table message_sortant (
    id            uuid primary key,
    nom_evenement varchar(120) not null,
    charge_utile  clob         not null,
    survenu_le    timestamp with time zone  not null,
    publie_le     timestamp with time zone,
    tentatives    integer      not null default 0
);

create index idx_message_sortant_a_publier on message_sortant (publie_le, survenu_le);
