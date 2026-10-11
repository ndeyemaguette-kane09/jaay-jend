alter table acteur add column statut_compte varchar(16) default 'ACTIF' not null;

create index idx_acteur_statut_compte on acteur (statut_compte);
