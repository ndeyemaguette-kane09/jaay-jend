create table consultation_dossier (
    id           uuid primary key,
    commande_id  uuid not null references commande (id),
    admin_id     uuid not null references acteur (id),
    consultee_le timestamp with time zone not null
);

create index idx_consultation_commande on consultation_dossier (commande_id);
