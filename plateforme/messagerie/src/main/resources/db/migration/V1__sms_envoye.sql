create table sms_envoye (
    demande_id   uuid primary key,
    destinataire varchar(20)   not null,
    texte        varchar(1000) not null,
    envoye_le    timestamp with time zone not null
);

create index sms_envoye_destinataire on sms_envoye (destinataire, envoye_le);
