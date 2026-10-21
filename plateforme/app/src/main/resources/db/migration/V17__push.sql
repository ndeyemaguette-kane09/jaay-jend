alter table notification add column push_traite_le timestamp with time zone;
update notification set push_traite_le = creee_le;

create table abonnement_push (
    id                uuid primary key,
    acteur_id         uuid          not null references acteur (id),
    point_terminaison varchar(1000) not null unique,
    cle_p256dh        varchar(120)  not null,
    cle_auth          varchar(60)   not null,
    cree_le           timestamp with time zone not null
);

create index idx_abonnement_push_acteur on abonnement_push (acteur_id);
create index idx_notification_push on notification (push_traite_le);
