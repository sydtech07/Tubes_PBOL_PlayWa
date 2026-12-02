USE playwa;

ALTER TABLE battle_record
    MODIFY COLUMN combat_log LONGTEXT NOT NULL;
