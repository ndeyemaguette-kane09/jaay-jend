insert into acteur (id, nom, telephone, role, zone, verifie, indice_fiabilite, cree_le) values
  ('11111111-1111-1111-1111-111111111111', 'Grossiste Thiaroye', '+221771000001', 'ACHETEUR', 'Dakar', true, 50, now()),
  ('22222222-2222-2222-2222-222222222222', 'Coopérative de Potou', '+221771000002', 'PRODUCTEUR', 'Potou', true, 85, now()),
  ('33333333-3333-3333-3333-333333333333', 'Ferme de Sangalkam', '+221771000003', 'PRODUCTEUR', 'Sangalkam', true, 60, now()),
  ('44444444-4444-4444-4444-444444444444', 'Transports Ndiaye', '+221771000004', 'TRANSPORTEUR', 'Dakar', true, 70, now())
on conflict (telephone) do nothing;

insert into offre (id, reference, producteur_id, filiere, quantite_kg, qualite, prix_par_kg,
                   disponible_le, lieu_nom, lieu_latitude, lieu_longitude, indice_fiabilite,
                   statut, canal, cree_le) values
  ('aaaaaaaa-0000-0000-0000-000000000001', 'OF-DEMO1', '22222222-2222-2222-2222-222222222222',
   'OIGNON', 4000, 'A', 160, current_date, 'Potou', 15.6300, -16.5300, 85, 'DISPONIBLE', 'SMS', now()),
  ('aaaaaaaa-0000-0000-0000-000000000002', 'OF-DEMO2', '33333333-3333-3333-3333-333333333333',
   'OIGNON', 1500, 'B', 190, current_date, 'Sangalkam', 14.7800, -17.2200, 60, 'DISPONIBLE', 'WEB', now())
on conflict (reference) do nothing;
