package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.accessibility.UiNode;
import com.stupidbeauty.sisterfuture.accessibility.UiNodeDumper;
import com.stupidbeauty.sisterfuture.accessibility.UiSelector;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * UiToolSupport —— 无障碍工具的公共辅助（T1 #985904850752）
 *
 * 收敛 8 个工具里重复的逻辑：
 * - 选择器解析（从工具入参构造 UiSelector）
 * - 无障碍权限检查 + 引导授权
 * - 统一的 permission_denied 错误返回
 * - 节点查找与候选摘要
 */
public class UiToolSupport
{
    private static final String TAG = "UiToolSupport";

    /** 引导用户前往无障碍设置授权。 */
    public static void openAccessibilitySettings(Context context)
    {
        try
        {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            FileLogger.i(TAG, "Opened accessibility settings");
        }
        catch (Exception e)
        {
            FileLogger.e(TAG, "Failed to open accessibility settings", e);
        }
    }

    /**
     * 构造统一的「无障碍未授权」返回体。
     */
    public static JSONObject permissionDeniedResult(Context context)
    {
        openAccessibilitySettings(context);
        JSONObject errorResult = new JSONObject();
        try
        {
            errorResult.put("status", "error");
            errorResult.put("error", "permission_denied");
            errorResult.put("message", "无障碍服务未启用。已自动打开设置页面，请前往 系统设置 → 无障碍 → 已下载的应用 → 未来姐姐 → 开启。开启后再次调用此工具即可。");
            errorResult.put("action", "已自动跳转到系统设置，请授权后重试");
        }
        catch (Exception e)
        {
            FileLogger.e(TAG, "Failed to build permission denied result", e);
        }
        return errorResult;
    }

    /**
     * 获取无障碍服务实例，未启用时返回 null。
     */
    public static UiAccessibilityService requireService(Context context)
    {
        UiAccessibilityService service = UiAccessibilityService.getInstance();
        if (service == null)
        {
            FileLogger.w(TAG, "Accessibility service not enabled");
        }
        return service;
    }

    /**
     * 从工具入参解析选择器。
     *
     * 支持的入参字段：
     *   text / resourceId / contentDesc / className —— 匹配值
     *   textMode / resourceIdMode / contentDescMode / classNameMode —— exact|contains|regex
     *   index —— 命中候选中的下标
     *   requireClickable —— 是否要求可点击
     *
     * 也支持把整组选择器放在 selector 子对象里。
     */
    public static UiSelector parseSelector(JSONObject arguments) throws Exception
    {
        JSONObject src = arguments;
        JSONObject nested = arguments.optJSONObject("selector");
        if (nested != null)
        {
            src = nested;
        }

        String text = src.optString("text", "");
        String resourceId = src.optString("resourceId", "");
        String contentDesc = src.optString("contentDesc", "");
        String className = src.optString("className", "");

        UiSelector.MatchMode textMode = parseMode(src.optString("textMode", "exact"));
        UiSelector.MatchMode idMode = parseMode(src.optString("resourceIdMode", "exact"));
        UiSelector.MatchMode descMode = parseMode(src.optString("contentDescMode", "exact"));
        UiSelector.MatchMode classMode = parseMode(src.optString("classNameMode", "exact"));

        boolean hasIndex = src.has("index") && !src.isNull("index");
        int index = src.optInt("index", 0);
        boolean requireClickable = src.optBoolean("requireClickable", false);

        return UiSelector.of(text, resourceId, contentDesc, className,
            textMode, idMode, descMode, classMode, hasIndex, index, requireClickable);
    }

    /**
     * 解析匹配模式。
     */
    public static UiSelector.MatchMode parseMode(String raw)
    {
        if (raw == null)
        {
            return UiSelector.MatchMode.EXACT;
        }
        String mode = raw.trim().toLowerCase();
        if ("contains".equals(mode))
        {
            return UiSelector.MatchMode.CONTAINS;
        }
        if ("regex".equals(mode))
        {
            return UiSelector.MatchMode.REGEX;
        }
        return UiSelector.MatchMode.EXACT;
    }

    /**
     * 在当前界面查找命中节点。
     *
     * @return 命中节点列表（未命中返回空列表）
     */
    public static List<UiNode> findInCurrent(UiAccessibilityService service, UiSelector selector)
    {
        List<UiNode> nodes = service.collectNodes();
        return UiNodeDumper.find(nodes, selector);
    }

    /**
     * 把命中候选转成便于阅读的摘要 JSON。
     */
    public static JSONArray summarizeHits(List<UiNode> hits)
    {
        try
        {
            return UiNodeDumper.summarize(hits);
        }
        catch (Exception e)
        {
            FileLogger.e(TAG, "Failed to summarize hits", e);
            return new JSONArray();
        }
    }

    /**
     * 构造「未找到元素」的返回体。
     */
    public static JSONObject notFoundResult(UiSelector selector, List<UiNode> allNodes)
    {
        JSONObject result = new JSONObject();
        try
        {
            result.put("status", "failed");
            result.put("message", "未找到匹配的元素。可用 dumpUiHierarchy 查看当前界面结构后再调整选择器。");
            result.put("selector", selector.toString());
            result.put("totalNodes", allNodes == null ? 0 : allNodes.size());
        }
        catch (Exception e)
        {
            FileLogger.e(TAG, "Failed to build not found result", e);
        }
        return result;
    }

    /**
     * 构造选择器参数说明（供各工具的 getDefinition 复用）。
     */
    public static JSONObject selectorProperties() throws Exception
    {
        return new JSONObject()
            .put("text", new JSONObject()
                .put("type", "string")
                .put("description", "按节点文本匹配"))
            .put("resourceId", new JSONObject()
                .put("type", "string")
                .put("description", "按 resource-id 匹配，如 com.xxx:id/btn_publish"))
            .put("contentDesc", new JSONObject()
                .put("type", "string")
                .put("description", "按 content-desc 匹配"))
            .put("className", new JSONObject()
                .put("type", "string")
                .put("description", "按控件类名匹配，如 android.widget.TextView"))
            .put("textMode", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"exact", "contains", "regex"}))
                .put("description", "文本匹配模式，默认 exact"))
            .put("resourceIdMode", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"exact", "contains", "regex"}))
                .put("description", "resource-id 匹配模式，默认 exact"))
            .put("contentDescMode", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"exact", "contains", "regex"}))
                .put("description", "content-desc 匹配模式，默认 exact"))
            .put("classNameMode", new JSONObject()
                .put("type", "string")
                .put("enum", new org.json.JSONArray(new String[]{"exact", "contains", "regex"}))
                .put("description", "类名匹配模式，默认 exact"));
    }
}