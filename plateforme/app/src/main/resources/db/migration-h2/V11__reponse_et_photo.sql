alter table offre add column besoin_id uuid references besoin (id);
alter table offre add column photo varchar(200);

create index idx_offre_besoin on offre (besoin_id);
