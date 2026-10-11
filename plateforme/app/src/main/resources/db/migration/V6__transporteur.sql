alter table commande add column transporteur_id uuid;

alter table commande add constraint fk_commande_transporteur
    foreign key (transporteur_id) references acteur (id);

create index idx_commande_transporteur on commande (transporteur_id);
