package com.stupidbeauty.sisterfuture.tool;

import android.content.Context;

import com.stupidbeauty.sisterfuture.accessibility.UiAccessibilityService;
import com.stupidbeauty.sisterfuture.accessibility.UiNode;
import com.stupidbeauty.sisterfuture.accessibility.UiSelector;
import com.stupidbeauty.sisterfuture.utils.FileLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * 界面元素查找工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 2）
 *
 * 按选择器在当前界面查找元素，返回候选列表。
 * 用于：确认某个按钮/输入框是否存在、在哪里、有几个。
 */
public class FindUiElementTool implements Tool {
    private static final String TAG = "FindUiElementTool";
    private final Context context;

    public FindUiElementTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "findUiElement";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "findUiElement");
            functionDef.put("description", "在当前界面按选择器查找元素，返回候选列表（文本 / resource-id / content-desc / 类名 / 坐标 / 是否可点击 / 层级路径）。\\n" +
                "当有多个候选时，index 参数指定取哪一个（默认取全部）。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", UiToolSupport.selectorProperties()
                .put("index", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，取命中候选中的第几个（从 0 开始）。不传则返回全部候选。"))
                .put("requireClickable", new JSONObject()
                    .put("type", "boolean")
                    .put("description", "是否只找可点击的节点，默认 false。"))
            );

            functionDef.put("parameters", parameters);
            return new JSONObject().put("type", "function").put("function", functionDef);
        } catch (Exception e) {
            FileLogger.e(TAG, "Failed to build definition", e);
            return new JSONObject();
        }
    }

    @Override
    public boolean shouldInclude() {
        return true;
    }

    @Override
    public boolean isAsync() {
        return false;
    }

    @Override
    public JSONObject execute(JSONObject arguments) throws Exception {
        UiAccessibilityService service = UiToolSupport.requireService(context);
        if (service == null) {
            return UiToolSupport.permissionDeniedResult(context);
        }

        UiSelector selector = UiToolSupport.parseSelector(arguments);
        if (selector.isEmpty()) {
            throw new IllegalArgumentException("选择器不能为空：请至少提供 text / resourceId / contentDesc / className 之一");
        }

        List<UiNode> allNodes = service.collectNodes();
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);

        JSONObject result = new JSONObject();
        result.put("status", hits.isEmpty() ? "failed" : "success");
        result.put("message", hits.isEmpty() ? "未找到匹配的元素" : "找到 " + hits.size() + " 个匹配元素");
        result.put("selector", selector.toString());
        result.put("count", hits.size());
        result.put("unique", hits.size() == 1);
        result.put("totalNodes", allNodes.size());
        JSONArray summary = UiToolSupport.summarizeHits(hits);
        result.put("elements", summary);
        if (hits.isEmpty()) {
            result.put("hint", "可先用 dumpUiHierarchy 查看当前界面有哪些元素，再调整选择器。");
        }
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要确认当前界面上是否存在某个按钮、输入框、文字时，调用 findUiElement。\\n" +
            "返回的 unique 字段告诉你是否唯一命中；多个候选时用 index 指定。\\n" +
            "textMode / resourceIdMode 等可设为 contains 或 regex 做模糊匹配。";
    }
}