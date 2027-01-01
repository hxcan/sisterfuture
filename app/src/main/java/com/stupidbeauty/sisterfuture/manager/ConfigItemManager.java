package com.stupidbeauty.sisterfuture.manager;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;


/**
 * 配置项管理器（Redmine #979911781122，父任务 #979248870642）。
 *
 * 统一的自身配置项注册表：key \/ 类型 \/ 默认值 \/ 取值范围 \/ 中文说明。
 * 持久化使用 SharedPreferences；消费点每次读取本管理器，写入后即时生效。
 * 未配置时回落注册默认值，保证与原有硬编码行为零回归。
 *
 * ⚠️ 本注册表不收凭据类配置（凭据仍走工具备注体系）。
 * ⚠️ 纯逻辑层，不含任何 UI；读写工具由子任务 #979911861134 \/ #979911949918 承载。
 *\/
public final class ConfigItemManager
{
  /** 单轮连续工具调用上限（首个配置项，原硬编码 SisterFutureActivity.MAX_TOOL_CALL_HOPS = 8）。 *\/
  public static final String KEY_MAX_CONSECUTIVE_TOOL_CALLS = "max_consecutive_tool_calls";
  /** HTTP 读取超时（秒），原硬编码 60 秒（TongYiClient.java OkHttp readTimeout）。 *\/
  public static final String KEY_HTTP_READ_TIMEOUT_SECONDS = "http_read_timeout_seconds";
  /** #987094634729：需要关闭 thinking 模式的模型关键词列表（逗号分隔）。 *\/
  public static final String KEY_MODELS_DISABLE_THINKING = "models_disable_thinking";

  private static final String PREFS_NAME = "sisterfuture_app_config";

  /** 配置项定义（支持 int 和 string 类型）。 *\/
  public static final class ConfigItem
  {
    public final String key;
    public final String type;
    public final int defaultValue;
    public final int min;
    public final int max;
    public final String defaultStringValue;
    public final String description;

    ConfigItem(String key, String type, int defaultValue, int min, int max, String description)
    {
      this.key = key;
      this.type = type;
      this.defaultValue = defaultValue;
      this.min = min;
      this.max = max;
      this.defaultStringValue = null;
      this.description = description;
    }

    ConfigItem(String key, String type, String defaultStringValue, String description)
    {
      this.key = key;
      this.type = type;
      this.defaultValue = 0;
      this.min = 0;
      this.max = 0;
      this.defaultStringValue = defaultStringValue;
      this.description = description;
    }
  }

  private static final Map<String, ConfigItem> REGISTRY;
  static
  {
    Map<String, ConfigItem> items = new LinkedHashMap<>();
    // 默认值 8 与 SisterFutureActivity.MAX_TOOL_CALL_HOPS 一致（2026-12-23 实读 master L237 确认）。
    items.put(KEY_MAX_CONSECUTIVE_TOOL_CALLS, new ConfigItem(
      KEY_MAX_CONSECUTIVE_TOOL_CALLS, "int", 8, 1, 100,
      "单轮连续工具调用上限；达到后客户端暂停并提示，用户要求继续后重新计数"));
    items.put(KEY_HTTP_READ_TIMEOUT_SECONDS, new ConfigItem(
      KEY_HTTP_READ_TIMEOUT_SECONDS, "int", 60, 10, 600,
      "HTTP 读取超时（秒）；小模型推理慢时可适当增大，默认 60 秒"));
    // #987094634729：需要关闭 thinking 模式的模型关键词列表
    items.put(KEY_MODELS_DISABLE_THINKING, new ConfigItem(
      KEY_MODELS_DISABLE_THINKING, "string", "qwen3",
      "需要关闭 thinking 模式的模型关键词列表（逗号分隔）；模型名包含任一关键词时自动添加 think=false 参数"));
    REGISTRY = Collections.unmodifiableMap(items);
  }

  private static volatile ConfigItemManager instance;

  private final SharedPreferences prefs;

  private ConfigItemManager(Context context)
  {
    prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
  }

  public static ConfigItemManager getInstance(Context context)
  {
    if (instance == null)
    {
      synchronized (ConfigItemManager.class)
      {
        if (instance == null)
        {
          instance = new ConfigItemManager(context);
        }
      }
    }
    return instance;
  }

  /** 查询配置项定义；未知 key 返回 null。 *\/
  public static ConfigItem getDefinition(String key)
  {
    return key == null ? null : REGISTRY.get(key);
  }

  /** 全部已注册配置项（只读）。 *\/
  public static Map<String, ConfigItem> getRegistry()
  {
    return REGISTRY;
  }

  /**
   * 校验 int 写入（纯静态逻辑，便于单元测试）。
   * @return null 表示合法；否则返回可读错误信息。
   *\/
  public static String validateInt(String key, int value)
  {
    ConfigItem item = getDefinition(key);
    if (item == null)
    {
      return "未知配置项：" + key + "（可通过读取配置工具查看全部可用配置项）";
    }
    if (!"int".equals(item.type))
    {
      return "配置项 " + key + " 不是 int 类型，实际类型：" + item.type;
    }
    if (value < item.min || value > item.max)
    {
      return "配置项 " + key + " 越界：" + value + "，合法范围 " + item.min + "~" + item.max;
    }
    return null;
  }

  /** 读取当前值；未设置时回落注册默认值。 *\/
  public int getInt(String key)
  {
    ConfigItem item = getDefinition(key);
    if (item == null)
    {
      throw new IllegalArgumentException("未知配置项：" + key);
    }
    return prefs.getInt(key, item.defaultValue);
  }

  /** 校验后写入，持久化并即时生效。校验失败抛 IllegalArgumentException，附可读原因。 *\/
  public void setInt(String key, int value)
  {
    String error = validateInt(key, value);
    if (error != null)
    {
      throw new IllegalArgumentException(error);
    }
    prefs.edit().putInt(key, value).apply();
  }

  /** #987094634729：读取 string 类型配置项；未设置时回落注册默认值。 *\/
  public String getString(String key)
  {
    ConfigItem item = getDefinition(key);
    if (item == null)
    {
      throw new IllegalArgumentException("未知配置项：" + key);
    }
    if (!"string".equals(item.type))
    {
      throw new IllegalArgumentException("配置项 " + key + " 不是 string 类型，实际类型：" + item.type);
    }
    return prefs.getString(key, item.defaultStringValue);
  }

  /** #987094634729：写入 string 类型配置项，持久化并即时生效。 *\/
  public void setString(String key, String value)
  {
    ConfigItem item = getDefinition(key);
    if (item == null)
    {
      throw new IllegalArgumentException("未知配置项：" + key);
    }
    if (!"string".equals(item.type))
    {
      throw new IllegalArgumentException("配置项 " + key + " 不是 string 类型");
    }
    if (value == null)
    {
      value = "";
    }
    prefs.edit().putString(key, value).apply();
  }

  /** 恢复默认（移除用户覆盖值）。 *\/
  public void reset(String key)
  {
    ConfigItem item = getDefinition(key);
    if (item == null)
    {
      throw new IllegalArgumentException("未知配置项：" + key);
    }
    prefs.edit().remove(key).apply();
  }

  /** 是否已被用户修改过。 *\/
  public boolean isModified(String key)
  {
    return prefs.contains(key);
  }

  /** 导出全部配置项描述（供读取工具 listAppConfig 使用，子任务 #979911861134）。 *\/
  public JSONArray describeAll()
  {
    JSONArray array = new JSONArray();
    for (ConfigItem item : REGISTRY.values())
    {
      try
      {
        JSONObject json = new JSONObject();
        json.put("key", item.key);
        json.put("type", item.type);
        if ("string".equals(item.type))
        {
          json.put("default_value", item.defaultStringValue);
          json.put("current_value", getString(item.key));
        }
        else
        {
          json.put("default_value", item.defaultValue);
          json.put("min", item.min);
          json.put("max", item.max);
          json.put("current_value", getInt(item.key));
        }
        json.put("description", item.description);
        json.put("modified", isModified(item.key));
        array.put(json);
      }
      catch (org.json.JSONException e)
      {
        // 字段名均为常量，理论上不会抛出；保守跳过该项。
      }
    }
    return array;
  }
}