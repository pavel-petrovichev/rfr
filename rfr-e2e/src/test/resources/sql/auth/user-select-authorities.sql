SELECT authority.authority FROM authority
JOIN `user` ON `user`.id = authority.user_id
WHERE `user`.username = ?
