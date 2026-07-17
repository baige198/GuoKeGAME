set @db = database();

set @exists = (
    select count(1)
    from information_schema.columns
    where table_schema = @db
      and table_name = 'gk_game'
      and column_name = 'system_requirement_text'
);
set @sql = if(@exists = 0,
    'alter table gk_game add column system_requirement_text text null comment ''系统需求原文'' after game_type_text',
    'select 1');
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @exists = (
    select count(1)
    from information_schema.columns
    where table_schema = @db
      and table_name = 'gk_game'
      and column_name = 'tech_spec_text'
);
set @sql = if(@exists = 0,
    'alter table gk_game add column tech_spec_text text null comment ''技术规格原文'' after system_requirement_text',
    'select 1');
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;
