alter table offre add column contenant varchar(16);
alter table offre add column poids_contenant_kg numeric(10,3);
alter table offre add column reponse_refusee boolean default false not null;

alter table besoin add column contenant varchar(16);
alter table besoin add column poids_contenant_kg numeric(10,3);

alter table acteur add column photo varchar(200);
