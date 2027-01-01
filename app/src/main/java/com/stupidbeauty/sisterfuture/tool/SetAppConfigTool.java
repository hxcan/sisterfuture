package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;

import com.stupidbeauty.sisterfuture.manager.ConfigItemManager;

import org.json.JSONArray;
import org.json.JSONObject;


/**
 * 写入自身配置项工具（Redmine #979911949918，父任务 #979248870642「对话即设置」）。
 *
 * setAppConfig(key, value)：经 ConfigItemManager 校验（key 存在性/类型/范围）后持久化，即时生效。
 * reset=true 时恢复默认（忽略 value）。校验失败返回可读错误，不写入。
 *
 * ⚠️ 授权约束：必须在用户明确要求调整某配置时才调用，不可自作主张（见默认增强提示词）。
 */
public class SetAppConfigTool implements Tool
{
  private final Context context;

  public SetAppConfigTool(Context context)
  {
    this.context = context.getApplicationContext();
  }

  @Override
  public String getName()
  {
    return "setAppConfig";
  }

  @Override
  public JSONObject getDefinition()
  {
    try
    {
      JSONObject functionDef = new JSONObject();
      functionDef.put("name", "setAppConfig");
      functionDef.put("description",
        "修改未来姐姐自身的配置项（对话即设置体系的写入端）。按 key 写入并经类型/范围校验，持久化后立即生效，重启后保持。"
        + "reset=true 时恢复该项默认值（忽略 value）。仅在用户明确要求调整某配置时调用。"
        + "可先用 listAppConfig 查看全部可调项及其范围。");

      functionDef.put("parameters", new JSONObject()
        .put("type", "object")
        .put("properties", new JSONObject()
          .put("key", new JSONObject()
            .put("type", "string")
            .put("description", "配置项 key，如 max_consecutive_tool_calls"))
          .put("value", new JSONObject()
            .put("type", new JSONArray().put("integer").put("boolean"))
            .put("description", "新值，类型须与配置项一致（int 项传整数，boolean 项传 true/false），合法范围以 listAppConfig 为准"))
          .put("reset", new JSONObject()
            .put("type", "boolean")
            .put("description", "可选：true 时恢复默认值，忽略 value。默认 false。")))
        .put("required", new JSONArray().put("key"))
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
    return "必须在用户明确要求调整某个配置项时才调用此工具，不可以自作主张地调用。"
      + "调用前若不确定 key 或合法范围，先用 listAppConfig 查询。"
      + "调用成功后向用户复述改动结果（旧值 → 新值）；恢复默认用 reset=true。"
      + "本工具不收凭据类配置（凭据仍走工具备注体系）。";
  }

  @Override
  public JSONObject execute(JSONObject arguments) throws Exception
  {
    JSONObject result = new JSONObject();

    String key = arguments != null ? arguments.optString("key", "").trim() : "";
    if (key.isEmpty())
    {
      result.put("status", "error");
      result.put("error", "缺少必需参数 key（可通过 listAppConfig 查看全部可用配置项）");
      return result;
    }

    ConfigItemManager.ConfigItem item = ConfigItemManager.getDefinition(key);
    if (item == null)
    {
      result.put("status", "error");
      result.put("error", "未知配置项：" + key + "（可通过 listAppConfig 查看全部可用配置项）");
      return result;
    }

    ConfigItemManager manager = ConfigItemManager.getInstance(context);
    boolean isBooleanItem = "boolean".equals(item.type);
    boolean reset = arguments.optBoolean("reset", false);

    if (reset)
    {
      // #987094634729：先读旧值再 reset，避免旧值误报为默认值
      if (isBooleanItem)
      {
        boolean oldValue = manager.getBoolean(key);
        manager.reset(key);
        result.put("old_value", oldValue);
        result.put("new_value", item.defaultBooleanValue);
      }
      else
      {
        int oldValue = manager.getInt(key);
        manager.reset(key);
        result.put("old_value", oldValue);
        result.put("new_value", item.defaultValue);
      }
      result.put("status", "success");
      result.put("key", key);
      result.put("reset_to_default", true);
      return result;
    }

    if (!arguments.has("value") || arguments.isNull("value"))
    {
      result.put("status", "error");
      String hint = isBooleanItem
        ? "（或传 reset=true 恢复默认值 " + item.defaultBooleanValue + "）"
        : "（或传 reset=true 恢复默认值 " + item.defaultValue + "）";
      result.put("error", "缺少必需参数 value" + hint);
      return result;
    }

    // #987094634729：boolean 配置项走 setBoolean 路径
    if (isBooleanItem)
    {
      boolean value;
      try
      {
        value = arguments.getBoolean("value");
      }
      catch (Exception e)
      {
        result.put("status", "error");
        result.put("error", "配置项 " + key + " 要求 boolean 类型的 value（true/false）");
        return result;
      }

      boolean oldValue = manager.getBoolean(key);
      manager.setBoolean(key, value);
      result.put("status", "success");
      result.put("key", key);
      result.put("old_value", oldValue);
      result.put("new_value", value);
      result.put("reset_to_default", false);
      return result;
    }

    int oldValue = manager.getInt(key);

    int value;
    try
    {
      value = arguments.getInt("value");
    }
    catch (Exception e)
    {
      result.put("status", "error");
      result.put("error", "配置项 " + key + " 要求 int 类型的 value，实际传入无法解析为整数");
      return result;
    }

    String validationError = ConfigItemManager.validateInt(key, value);
    if (validationError != null)
    {
      result.put("status", "error");
      result.put("error", validationError);
      return result;
    }

    manager.setInt(key, value);
    result.put("status", "success");
    result.put("key", key);
    result.put("old_value", oldValue);
    result.put("new_value", value);
    result.put("reset_to_default", false);
    return result;
  }
}