create table verification_numero (
    telephone              varchar(20)  primary key,
    motif                  varchar(20)  not null,
    nom                    varchar(160),
    role                   varchar(20),
    zone                   varchar(120),
    empreinte_mot_de_passe varchar(100),
    empreinte_code         varchar(100) not null,
    essais                 integer      not null,
    envoye_le              timestamp with time zone not null,
    expire_le              timestamp with time zone not null
);
