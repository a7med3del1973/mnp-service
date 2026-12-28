INSERT INTO mobile_operator (code, name, organization_key) VALUES ('VODAFONE', 'Vodafone', 'vodafone');
INSERT INTO mobile_operator (code, name, organization_key) VALUES ('ETISALAT', 'Etisalat', 'etisalat');
INSERT INTO mobile_operator (code, name, organization_key) VALUES ('ORANGE',   'Orange',   'orange');

INSERT INTO operator_number_range (operator_id, range_start, range_end)
SELECT id, '01000000000', '01099999999' FROM mobile_operator WHERE code = 'VODAFONE';

INSERT INTO operator_number_range (operator_id, range_start, range_end)
SELECT id, '01100000000', '01199999999' FROM mobile_operator WHERE code = 'ETISALAT';

INSERT INTO operator_number_range (operator_id, range_start, range_end)
SELECT id, '01200000000', '01299999999' FROM mobile_operator WHERE code = 'ORANGE';