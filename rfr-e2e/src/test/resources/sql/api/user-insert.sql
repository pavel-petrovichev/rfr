INSERT INTO `user` (username, country_id)
SELECT ?, id FROM country WHERE code = ?
