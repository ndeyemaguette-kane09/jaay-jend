alter table besoin add column code varchar(8);

update besoin set code = concat('D', upper(substring(replace(cast(id as varchar(36)), '-', ''), 1, 5)));

create unique index besoin_code on besoin (code);
