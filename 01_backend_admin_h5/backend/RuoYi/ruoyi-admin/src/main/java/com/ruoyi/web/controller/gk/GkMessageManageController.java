package com.ruoyi.web.controller.gk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

@Controller
@RequestMapping("/gk/messageManage")
public class GkMessageManageController extends BaseController
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String PREFIX = "gk/messageManage";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @RequiresPermissions("gk:messageManage:view")
    @GetMapping()
    public String messageManage(ModelMap mmap)
    {
        mmap.put("messagesJson", toJson(getMessageItems()));
        return PREFIX + "/messageManage";
    }

    @RequiresPermissions("gk:messageManage:edit")
    @Log(title = "\u7559\u8a00\u7ba1\u7406", businessType = BusinessType.UPDATE)
    @PostMapping("/save")
    @ResponseBody
    public AjaxResult save(@RequestParam(value = "messagesJson", required = false) String messagesJson)
    {
        List<Map<String, Object>> sanitized = sanitizeMessages(parseMessages(messagesJson));
        ensureMessageTable();
        jdbcTemplate.update("delete from gk_h5_rank_message");
        for (Map<String, Object> item : sanitized)
        {
            jdbcTemplate.update(
                "insert into gk_h5_rank_message (id, title, content, author, reply, reply_author, enabled, created_at, reply_at, update_by, update_time) "
                    + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                readString(item, "id", "rank-" + System.nanoTime()),
                readString(item, "title", "\u7559\u8a00"),
                readString(item, "content", ""),
                readString(item, "author", "\u8bbf\u5ba2"),
                readString(item, "reply", ""),
                readString(item, "reply_author", "\u679c\u58f3\u8fd0\u8425"),
                readBoolean(item, "enabled", true),
                toTimestamp(readString(item, "created_at", nowText())),
                toNullableTimestamp(readString(item, "reply_at", "")),
                getLoginName(),
                new java.sql.Timestamp(System.currentTimeMillis()));
        }
        return AjaxResult.success("\u7559\u8a00\u914d\u7f6e\u5df2\u4fdd\u5b58");
    }

    private List<Map<String, Object>> parseMessages(String messagesJson)
    {
        if (StringUtils.isBlank(messagesJson))
        {
            return new ArrayList<Map<String, Object>>();
        }
        try
        {
            List<Map<String, Object>> parsed = OBJECT_MAPPER.readValue(messagesJson,
                new TypeReference<List<Map<String, Object>>>() {});
            return parsed == null ? new ArrayList<Map<String, Object>>() : parsed;
        }
        catch (Exception ex)
        {
            return new ArrayList<Map<String, Object>>();
        }
    }

    private List<Map<String, Object>> getMessageItems()
    {
        ensureMessageTable();
        return jdbcTemplate.queryForList(
            "select id, title, content, author, reply, reply_author, enabled, "
                + "date_format(created_at, '%Y-%m-%d %H:%i:%s') as created_at, "
                + "date_format(reply_at, '%Y-%m-%d %H:%i:%s') as reply_at "
                + "from gk_h5_rank_message order by created_at desc, id desc");
    }

    private List<Map<String, Object>> sanitizeMessages(List<Map<String, Object>> source)
    {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> item : source)
        {
            if (item == null || item.isEmpty())
            {
                continue;
            }
            String title = limit(readString(item, "title", ""), 24);
            String content = limit(readString(item, "content", ""), 120);
            if (StringUtils.isBlank(title) || StringUtils.isBlank(content))
            {
                continue;
            }
            Map<String, Object> normalized = new LinkedHashMap<String, Object>();
            normalized.put("id", StringUtils.defaultIfBlank(readString(item, "id", ""), "rank-" + System.nanoTime()));
            normalized.put("title", title);
            normalized.put("content", content);
            normalized.put("author", limit(readString(item, "author", "\u8bbf\u5ba2"), 24));
            normalized.put("reply", limit(readString(item, "reply", ""), 180));
            normalized.put("reply_author", limit(readString(item, "reply_author", "\u679c\u58f3\u8fd0\u8425"), 24));
            normalized.put("created_at", StringUtils.defaultIfBlank(readString(item, "created_at", ""), nowText()));
            normalized.put("reply_at", resolveReplyTime(item));
            normalized.put("enabled", readBoolean(item, "enabled", true));
            result.add(normalized);
            if (result.size() >= 120)
            {
                break;
            }
        }
        return result;
    }

    private String resolveReplyTime(Map<String, Object> item)
    {
        String reply = readString(item, "reply", "");
        String replyAt = readString(item, "reply_at", "");
        if (StringUtils.isNotBlank(reply) && StringUtils.isBlank(replyAt))
        {
            return nowText();
        }
        return replyAt;
    }

    private void ensureMessageTable()
    {
        jdbcTemplate.execute("create table if not exists gk_h5_rank_message ("
            + "id varchar(64) not null primary key,"
            + "title varchar(64) not null,"
            + "content varchar(255) not null,"
            + "author varchar(64) default '',"
            + "reply varchar(255) default '',"
            + "reply_author varchar(64) default '',"
            + "enabled tinyint(1) not null default 1,"
            + "created_at datetime not null,"
            + "reply_at datetime null,"
            + "update_by varchar(64) default '',"
            + "update_time datetime null"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private java.sql.Timestamp toTimestamp(String value)
    {
        try
        {
            return java.sql.Timestamp.valueOf(StringUtils.defaultIfBlank(value, nowText()));
        }
        catch (Exception ex)
        {
            return new java.sql.Timestamp(System.currentTimeMillis());
        }
    }

    private java.sql.Timestamp toNullableTimestamp(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        return toTimestamp(value);
    }

    private String toJson(Object value)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(value);
        }
        catch (Exception ex)
        {
            return "[]";
        }
    }

    private String readString(Map<String, Object> item, String key, String defaultValue)
    {
        if (item == null || !item.containsKey(key))
        {
            return defaultValue;
        }
        if (item.get(key) == null)
        {
            return defaultValue;
        }
        return StringUtils.defaultIfBlank(StringUtils.trimToEmpty(String.valueOf(item.get(key))), defaultValue);
    }

    private boolean readBoolean(Map<String, Object> item, String key, boolean defaultValue)
    {
        if (item == null || !item.containsKey(key))
        {
            return defaultValue;
        }
        Object value = item.get(key);
        if (value instanceof Boolean)
        {
            return ((Boolean) value).booleanValue();
        }
        String text = StringUtils.trimToEmpty(String.valueOf(value));
        if (StringUtils.isBlank(text))
        {
            return defaultValue;
        }
        return "1".equals(text) || "true".equalsIgnoreCase(text) || "yes".equalsIgnoreCase(text)
            || "on".equalsIgnoreCase(text);
    }

    private String nowText()
    {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
    }

    private String limit(String value, int max)
    {
        String normalized = StringUtils.trimToEmpty(value);
        return normalized.length() <= max ? normalized : normalized.substring(0, max);
    }
}
