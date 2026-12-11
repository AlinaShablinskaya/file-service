CREATE OR REPLACE PROCEDURE delete_source_cascade(sourceId varchar)
LANGUAGE plpgsql AS $$
DECLARE
    v_folder_ids varchar[];
    v_file_ids varchar[];
BEGIN
    UPDATE source_entity SET root_folder_id = NULL WHERE id = sourceId;

    WITH RECURSIVE tree AS (
        SELECT f.id FROM folder_entity f WHERE f.source_id = sourceId
        UNION ALL
        SELECT f.id FROM folder_entity f JOIN tree t ON f.parent_id = t.id
    )
    SELECT array_agg(id) INTO v_folder_ids FROM tree;

    IF v_folder_ids IS NULL THEN
        RETURN;
    END IF;

    SELECT array_agg(id) INTO v_file_ids
    FROM file_entity
    WHERE source_id = sourceId OR folder_id = ANY(v_folder_ids);

    IF v_file_ids IS NOT NULL THEN
        DELETE FROM file_share_entity WHERE file_id = ANY(v_file_ids);
        DELETE FROM file_version_entity WHERE file_id = ANY(v_file_ids);
        DELETE FROM file_access_entity
        WHERE (target_type = 'FILE' AND target_id = ANY(v_file_ids))
           OR (target_type = 'FOLDER' AND target_id = ANY(v_folder_ids));
        DELETE FROM file_entity WHERE id = ANY(v_file_ids);
    END IF;

    DELETE FROM folder_entity WHERE id = ANY(v_folder_ids);
END;
$$;
