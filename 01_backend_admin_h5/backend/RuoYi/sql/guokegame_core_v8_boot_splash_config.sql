INSERT INTO sys_config
    (config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark)
SELECT
    '果壳启动页-广告图片',
    'gk.boot.splashImageUrl',
    'https://www.baozangtuku.com/d/file/p/20250715/small957ff69c25e0b51c5fa35a6f32dbcbac.jpg',
    'N',
    'admin',
    NOW(),
    '',
    NULL,
    '启动页顶部大图，支持可访问的完整图片地址'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE config_key = 'gk.boot.splashImageUrl'
);

UPDATE sys_config
SET config_value = 'https://www.baozangtuku.com/d/file/p/20250715/small957ff69c25e0b51c5fa35a6f32dbcbac.jpg',
    update_time = NOW()
WHERE config_key = 'gk.boot.splashImageUrl'
  AND (config_value IS NULL OR config_value = '' OR config_value = 'https://t.alcy.cc/moemp' OR config_value = 'https://www.baozangtuku.com/shouji/');

INSERT INTO sys_config
    (config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark)
SELECT
    '果壳启动页-广告跳转链接',
    'gk.boot.splashTargetUrl',
    '',
    'N',
    'admin',
    NOW(),
    '',
    NULL,
    '启动页点击后跳转的完整链接，可为空'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE config_key = 'gk.boot.splashTargetUrl'
);
