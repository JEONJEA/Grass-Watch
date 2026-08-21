-- Preserve existing target data while preventing a target from referencing
-- a group owned by a different user.
UPDATE monitor_target target
LEFT JOIN target_groups target_group ON target.group_id = target_group.id
SET target.group_id = NULL
WHERE target.group_id IS NOT NULL
  AND (
      target.user_id IS NULL
      OR target_group.id IS NULL
      OR target.user_id <> target_group.user_id
  );

ALTER TABLE target_groups
    ADD CONSTRAINT uk_target_groups_id_owner UNIQUE (id, user_id);

ALTER TABLE monitor_target
    ADD CONSTRAINT fk_monitor_target_group_owner
    FOREIGN KEY (group_id, user_id)
    REFERENCES target_groups (id, user_id)
    ON DELETE RESTRICT;
