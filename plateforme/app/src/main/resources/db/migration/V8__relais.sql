alter table acteur add column canal_contact varchar(8) default 'SMS' not null;

create table tache_appel (
    id               uuid primary key,
    producteur_id    uuid         not null references acteur (id),
    message          varchar(400) not null,
    code_proposition varchar(16),
    creee_le         timestamp with time zone not null,
    traitee_le       timestamp with time zone,
    traitee_par      uuid references acteur (id),
    decision         varchar(16),
    note             varchar(240),
    lu_au_producteur boolean      not null default false
);

create index idx_tache_appel_ouverte on tache_appel (traitee_le);
