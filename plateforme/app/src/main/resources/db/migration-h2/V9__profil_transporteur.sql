create table profil_transporteur (
    acteur_id   uuid primary key references acteur (id),
    vehicule    varchar(80),
    capacite_kg integer,
    zones       varchar(300),
    disponible  boolean not null default true
);
