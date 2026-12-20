INSERT INTO authority (user_id, authority)
SELECT id, ? FROM `user` WHERE username = ?
