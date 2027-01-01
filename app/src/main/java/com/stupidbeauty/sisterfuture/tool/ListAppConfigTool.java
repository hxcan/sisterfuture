package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;

import com.stupidbeauty.sisterfuture.manager.ConfigItemManager;

import org.json.JSONArray;
import org.json.JSONObject;


/**
 * 读取自身配置项工具（Redmine #979911861134，父任务 #979248870642「对话即设置」）。
 *
 * 无参数时返回全部已注册配置项；可选 key 参数读单项。
 * 数据来源：ConfigItemManager 注册表（单一事实源）。只读，无任何写入副作用。
 */
public class ListAppConfigTool implements Tool
{
  private final Context context;

  public ListAppConfigTool(Context context)
  {
    this.context = context.getApplicationContext();
  }

  @Override
  public String getName()
  {
    return "listAppConfig";
  }

  @Override
  public JSONObject getDefinition()
  {
    try
    {
      JSONObject functionDef = new JSONObject();
      functionDef.put("name", "listAppConfig");
      functionDef.put("description",
        "读取未来姐姐自身的可配置项。不传参数时一次返回全部配置项（key/当前值/默认值/类型/取值范围/说明/是否已修改）；"
        + "传 key 时只返回该项。用户询问「有哪些可调的配置」「当前某配置是多少」时调用。只读，无副作用。");

      functionDef.put("parameters", new JSONObject()
        .put("type", "object")
        .put("properties", new JSONObject()
          .put("key", new JSONObject()
            .put("type", "string")
            .put("description", "可选：配置项 key（如 max_consecutive_tool_calls）。不传则返回全部。")))
        .put("required", new JSONArray())
      );

      return new JSONObject()
        .put("type", "function")
        .put("function", functionDef);
    }
    catch (Exception e)
    {
      return new JSONObject();
    }
  }

  @Override
  public boolean shouldInclude()
  {
    return true;
  }

  @Override
  public String getDefaultSystemPromptEnhancement()
  {
    return "用于读取未来姐姐自身配置项（对话即设置体系的读取端）。"
      + "用户想了解可调选项或某配置当前值时调用；与 setAppConfig 配对使用。"
      + "本工具只读，不修改任何配置；配置项不含凭据（凭据仍走工具备注体系）。";
  }

  @Override
  public JSONObject execute(JSONObject arguments) throws Exception
  {
    ConfigItemManager manager = ConfigItemManager.getInstance(context);
    String key = arguments != null ? arguments.optString("key", "").trim() : "";

    JSONObject result = new JSONObject();
    if (key.isEmpty())
    {
      result.put("status", "success");
      result.put("items", manager.describeAll());
      return result;
    }

    ConfigItemManager.ConfigItem item = ConfigItemManager.getDefinition(key);
    if (item == null)
    {
      result.put("status", "error");
      result.put("error", "未知配置项：" + key + "（不传 key 可查看全部可用配置项）");
      return result;
    }

    JSONObject single = new JSONObject();
    single.put("key", item.key);
    single.put("type", item.type);
    // #987094634729：按类型分派读取（boolean 走 getBoolean，int 走原路径）
    if ("boolean".equals(item.type))
    {
      single.put("default_value", item.defaultBooleanValue);
      single.put("current_value", manager.getBoolean(item.key));
    }
    else
    {
      single.put("default_value", item.defaultValue);
      single.put("min", item.min);
      single.put("max", item.max);
      single.put("current_value", manager.getInt(item.key));
    }
    single.put("description", item.description);
    single.put("modified", manager.isModified(item.key));

    result.put("status", "success");
    result.put("items", new JSONArray().put(single));
    return result;
  }
}