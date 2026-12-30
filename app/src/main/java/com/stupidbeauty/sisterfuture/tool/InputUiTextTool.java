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
 * 界面文本输入工具（T1 #985904850752 —— 无障碍套件 8 个通用工具之 4）
 *
 * 按选择器找到输入框并写入文本。
 */
public class InputUiTextTool implements Tool {
    private static final String TAG = "InputUiTextTool";
    private final Context context;

    public InputUiTextTool(Context context) {
        this.context = context;
    }

    @Override
    public String getName() {
        return "inputUiText";
    }

    @Override
    public JSONObject getDefinition() {
        try {
            JSONObject functionDef = new JSONObject();
            functionDef.put("name", "inputUiText");
            functionDef.put("description", "在界面上的输入框中写入文本。先按选择器定位输入框，再写入。\\n" +
                "append=true 时追加到现有文本，否则覆盖。\\n" +
                "需要无障碍权限。");

            JSONObject parameters = new JSONObject();
            parameters.put("type", "object");
            parameters.put("properties", UiToolSupport.selectorProperties()
                .put("text", new JSONObject()
                    .put("type", "string")
                    .put("description", "要写入的文本内容"))
                .put("append", new JSONObject()
                    .put("type", "boolean")
                    .put("description", "是否追加到现有文本，默认 false（覆盖）"))
                .put("index", new JSONObject()
                    .put("type", "integer")
                    .put("description", "可选，取命中候选中的第几个（从 0 开始），默认 0。"))
            );
            parameters.put("required", new org.json.JSONArray(new String[]{"text"}));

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

        String inputText = arguments.optString("text", null);
        if (inputText == null) {
            throw new IllegalArgumentException("text 参数不能为空：要写入的文本内容");
        }
        boolean append = arguments.optBoolean("append", false);

        UiSelector selector = UiToolSupport.parseSelector(arguments);
        if (selector.isEmpty()) {
            throw new IllegalArgumentException("选择器不能为空：请至少提供 text / resourceId / contentDesc / className 之一");
        }

        List<UiNode> allNodes = service.collectNodes();
        List<UiNode> hits = UiToolSupport.findInCurrent(service, selector);
        if (hits.isEmpty()) {
            JSONObject notFound = UiToolSupport.notFoundResult(selector, allNodes);
            notFound.put("totalNodes", allNodes.size());
            return notFound;
        }

        UiNode target = hits.get(0);
        String outcome = service.inputText(target, inputText, append);

        JSONObject result = new JSONObject();
        result.put("status", outcome.contains("成功") ? "success" : "failed");
        result.put("message", outcome);
        result.put("selector", selector.toString());
        result.put("hitCount", hits.size());
        result.put("target", target.describe());
        result.put("writtenLength", inputText.length());
        result.put("append", append);
        JSONArray summary = UiToolSupport.summarizeHits(hits);
        result.put("elements", summary);
        if (hits.size() > 1) {
            result.put("hint", "命中多个元素，已写入第一个。如需指定其他候选，请用 index 参数。");
        }
        return result;
    }

    @Override
    public String getDefaultSystemPromptEnhancement() {
        return "当需要向界面上的输入框（如标题框、正文框、搜索框）写入文本时，调用 inputUiText。\\n" +
            "先用 findUiElement 确认输入框选择器，再写入。\\n" +
            "默认覆盖原有内容；需要追加时传 append=true。";
    }
}