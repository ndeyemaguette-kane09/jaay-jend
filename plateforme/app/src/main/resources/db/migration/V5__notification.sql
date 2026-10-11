create table notification (
    id              uuid primary key,
    destinataire_id uuid         not null references acteur (id),
    texte           varchar(240) not null,
    lien            varchar(120),
    creee_le        timestamp with time zone not null,
    lue             boolean      not null default false
);

create index idx_notification_destinataire on notification (destinataire_id, lue);
